package com.loja.virtual;

import static org.assertj.core.api.Assertions.*;

import com.loja.virtual.gateway.EmailEnvioException;
import com.loja.virtual.gateway.EmailGateway;
import com.loja.virtual.model.EmailPendente;
import com.loja.virtual.model.RecuperacaoSenha;
import com.loja.virtual.repository.EmailPendenteRepository;
import com.loja.virtual.repository.RecuperacaoSenhaRepository;
import com.loja.virtual.service.EmailCriptografia;
import com.loja.virtual.service.EmailFilaService;
import com.loja.virtual.service.EmailJob;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(
    classes = LojaVirtualApplication.class,
    properties = {
      "loja.recuperacao.intervalo-ms=3600000",
      "loja.recuperacao.chave=0000000000000000000000000000000000000000000000000000000000000000"
    })
@ActiveProfiles("test")
@Import(EmailFilaTest.Configuracao.class)
class EmailFilaTest {
  // Futuro relativo evita interferência dos jobs de outros contextos Spring em qualquer data.
  private static final Instant INICIO = Instant.now().plus(Duration.ofDays(1))
      .truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
  private final List<UUID> criados = new ArrayList<>();
  @Autowired EmailFilaService fila;
  @Autowired EmailJob job;
  @Autowired EmailPendenteRepository emails;
  @Autowired RecuperacaoSenhaRepository recuperacoes;
  @Autowired EmailCriptografia criptografia;
  @Autowired TransactionTemplate transacao;
  @Autowired RelogioFila clock;
  @Autowired GatewayFila gateway;

  @BeforeEach
  void preparar() {
    clock.definir(INICIO);
    gateway.limpar();
  }

  @AfterEach
  void encerrarSomenteDadosDoTeste() {
    transacao.executeWithoutResult(
        status -> {
          for (var id : criados) {
            emails.bloquear(id).ifPresent(
                email -> {
                  if ("PENDENTE".equals(email.getEstado()) || "ENVIANDO".equals(email.getEstado()))
                    email.setEstado("CANCELADO");
                  email.setPayloadCifrado(null);
                  email.setLeaseAte(null);
                  email.setLeaseToken(null);
                });
          }
        });
  }

  @Test
  void limitaCincoTentativasComEsperasProgressivasESemAnteciparEnvio() {
    var id = criar(Duration.ofMinutes(30));
    gateway.falhar(chave(id), new EmailEnvioException("EMAIL_PROVEDOR_INDISPONIVEL", true, 0));
    executarAteTentativa(id, 1);
    int tentativa = 1;
    for (int espera : new int[] {30, 60, 120, 300}) {
      var email = obter(id);
      assertThat(email.getEstado()).isEqualTo("PENDENTE");
      assertThat(email.getTentativas()).isEqualTo(tentativa);
      assertThat(email.getProximaTentativa()).isEqualTo(clock.instant().plusSeconds(espera));
      assertThat(email.getPayloadCifrado()).isNotBlank();
      assertThat(email.getLeaseToken()).isNull();
      clock.avancar(espera - 1);
      job.executar();
      assertThat(gateway.envios(chave(id))).hasSize(tentativa);
      clock.avancar(1);
      executarAteTentativa(id, ++tentativa);
    }
    var finalizado = obter(id);
    assertEncerrado(finalizado, "FALHA");
    assertThat(finalizado.getTentativas()).isEqualTo(5);
    assertThat(finalizado.getUltimoErro()).isEqualTo("EMAIL_PROVEDOR_INDISPONIVEL");
    clock.avancar(600);
    job.executar();
    assertThat(gateway.envios(chave(id))).hasSize(5);
  }

  @Test
  void respeitaRetryAfterMaiorQueBackoffEExpiraQuandoNaoHaTempoParaRetry() {
    var id = criar(Duration.ofMinutes(30));
    gateway.falhar(chave(id), new EmailEnvioException("EMAIL_PROVEDOR_INDISPONIVEL", true, 180));
    executarAteTentativa(id, 1);
    assertThat(obter(id).getProximaTentativa()).isEqualTo(INICIO.plusSeconds(180));
    gateway.sucesso(chave(id));
    clock.avancar(179);
    job.executar();
    assertThat(gateway.envios(chave(id))).hasSize(1);
    clock.avancar(1);
    executarAteTentativa(id, 2);
    assertEncerrado(obter(id), "ENVIADO");

    var curto = criar(Duration.ofSeconds(45));
    gateway.falhar(chave(curto), new EmailEnvioException("EMAIL_PROVEDOR_INDISPONIVEL", true, 60));
    executarAteTentativa(curto, 1);
    assertEncerrado(obter(curto), "EXPIRADO");
    assertThat(gateway.envios(chave(curto))).hasSize(1);
  }

  @Test
  void gatewayExecutaForaDeTransacaoComMensagemEChaveIdenticasNosRetries() {
    var id = criar(Duration.ofMinutes(30));
    String cifrado = obter(id).getPayloadCifrado();
    var esperado = criptografia.decifrar(cifrado);
    gateway.falhar(chave(id), new EmailEnvioException("EMAIL_PROVEDOR_INDISPONIVEL", true, 0));
    executarAteTentativa(id, 1);
    assertThat(obter(id).getPayloadCifrado()).isEqualTo(cifrado);
    gateway.sucesso(chave(id));
    clock.avancar(30);
    executarAteTentativa(id, 2);
    var envios = gateway.envios(chave(id));
    assertThat(envios).hasSize(2);
    assertThat(envios).allSatisfy(
        envio -> {
          assertThat(envio.mensagem()).isEqualTo(esperado);
          assertThat(envio.chave()).isEqualTo(chave(id));
          assertThat(envio.transacaoAtiva()).isFalse();
        });
    assertEncerrado(obter(id), "ENVIADO");
    assertThat(obter(id).getUltimoErro()).isNull();
  }

  @Test
  void falhaPermanenteOuConteudoCorrompidoEncerraSemRetryEApagaPayload() {
    var rejeitado = criar(Duration.ofMinutes(30));
    gateway.falhar(chave(rejeitado), new EmailEnvioException("EMAIL_ENVIO_REJEITADO", false, 0));
    executarAteTentativa(rejeitado, 1);
    assertEncerrado(obter(rejeitado), "FALHA");
    assertThat(obter(rejeitado).getUltimoErro()).isEqualTo("EMAIL_ENVIO_REJEITADO");

    var corrompido = criar(Duration.ofMinutes(30));
    transacao.executeWithoutResult(
        status -> emails.bloquear(corrompido).orElseThrow().setPayloadCifrado("conteudo-invalido"));
    executarAteTentativa(corrompido, 1);
    assertEncerrado(obter(corrompido), "FALHA");
    assertThat(obter(corrompido).getUltimoErro()).isEqualTo("EMAIL_CONTEUDO_INVALIDO");
    assertThat(gateway.envios(chave(corrompido))).isEmpty();
    clock.avancar(600);
    job.executar();
    assertThat(gateway.envios(chave(rejeitado))).hasSize(1);
    assertThat(gateway.envios(chave(corrompido))).isEmpty();
  }

  @Test
  void expiracaoEncerraPendentesELeasesSemEnviarNemRessuscitarEstado() {
    var pendente = criar(Duration.ofSeconds(30));
    var ocupado = criar(Duration.ofSeconds(30));
    var lease = fila.iniciar(ocupado).orElseThrow();
    clock.avancar(30);
    job.executar();
    assertEncerrado(obter(pendente), "EXPIRADO");
    assertEncerrado(obter(ocupado), "EXPIRADO");
    fila.concluir(ocupado, lease.lease(), null);
    assertEncerrado(obter(ocupado), "EXPIRADO");
    assertThat(fila.iniciar(pendente)).isEmpty();
    assertThat(gateway.envios(chave(pendente))).isEmpty();
    assertThat(gateway.envios(chave(ocupado))).isEmpty();
  }

  @Test
  void retomaLeaseAposReinicioEIgnoraConclusaoDoWorkerAntigo() {
    var id = criar(Duration.ofMinutes(30));
    var primeiro = fila.iniciar(id).orElseThrow();
    assertThat(obter(id).getEstado()).isEqualTo("ENVIANDO");
    assertThat(obter(id).getLeaseAte()).isEqualTo(INICIO.plusSeconds(60));
    clock.avancar(59);
    assertThat(fila.iniciar(id)).isEmpty();
    clock.avancar(1);
    var retomado = fila.iniciar(id).orElseThrow();
    assertThat(retomado.lease()).isNotEqualTo(primeiro.lease());
    assertThat(retomado.payloadCifrado()).isEqualTo(primeiro.payloadCifrado());
    assertThat(retomado.chave()).isEqualTo(primeiro.chave());
    assertThat(obter(id).getTentativas()).isEqualTo(2);
    fila.concluir(id, primeiro.lease(), null);
    assertThat(obter(id).getEstado()).isEqualTo("ENVIANDO");
    assertThat(obter(id).getLeaseToken()).isEqualTo(retomado.lease());
    fila.concluir(id, primeiro.lease(), new EmailEnvioException("EMAIL_ENVIO_REJEITADO", false, 0));
    assertThat(obter(id).getEstado()).isEqualTo("ENVIANDO");
    fila.concluir(id, retomado.lease(), null);
    assertEncerrado(obter(id), "ENVIADO");
    fila.concluir(id, primeiro.lease(), new EmailEnvioException("EMAIL_PROVEDOR_INDISPONIVEL", true, 0));
    assertEncerrado(obter(id), "ENVIADO");
  }

  @Test
  void quedasDoWorkerTambemRespeitamLimiteDeCincoTentativas() {
    var id = criar(Duration.ofMinutes(30));
    for (int tentativa = 1; tentativa <= 5; tentativa++) {
      assertThat(fila.iniciar(id)).isPresent();
      assertThat(obter(id).getTentativas()).isEqualTo(tentativa);
      clock.avancar(60);
    }
    assertThat(fila.iniciar(id)).isEmpty();
    assertEncerrado(obter(id), "FALHA");
    assertThat(obter(id).getUltimoErro()).isEqualTo("EMAIL_TENTATIVAS_ESGOTADAS");
  }

  @Test
  void workersConcorrentesAdquiremSomenteUmLeaseNoPostgresql() throws Exception {
    var id = criar(Duration.ofMinutes(30));
    var inicio = new CyclicBarrier(2);
    var executor = Executors.newFixedThreadPool(2);
    try {
      var primeiro = executor.submit(() -> {
        inicio.await(5, TimeUnit.SECONDS);
        return fila.iniciar(id);
      });
      var segundo = executor.submit(() -> {
        inicio.await(5, TimeUnit.SECONDS);
        return fila.iniciar(id);
      });
      var resultados = List.of(primeiro.get(10, TimeUnit.SECONDS), segundo.get(10, TimeUnit.SECONDS));
      assertThat(resultados.stream().filter(java.util.Optional::isPresent).count()).isEqualTo(1);
      assertThat(obter(id).getTentativas()).isEqualTo(1);
      assertThat(obter(id).getEstado()).isEqualTo("ENVIANDO");
    } finally {
      executor.shutdownNow();
    }
  }

  @Test
  void recuperacaoSemUsuarioNaoEnviaEEliminaConteudoDaFila() {
    var id = criar(Duration.ofMinutes(30));
    transacao.executeWithoutResult(
        status -> {
          var recuperacao = new RecuperacaoSenha();
          recuperacao.setId(UUID.randomUUID());
          recuperacao.setTokenHash(UUID.randomUUID().toString().replace("-", "")
              + UUID.randomUUID().toString().replace("-", ""));
          recuperacao.setCriadoEm(clock.instant());
          recuperacao.setExpiraEm(clock.instant().plusSeconds(1800));
          recuperacoes.saveAndFlush(recuperacao);
          emails.bloquear(id).orElseThrow().setRecuperacaoId(recuperacao.getId());
        });
    assertThat(fila.iniciar(id)).isEmpty();
    assertEncerrado(obter(id), "CANCELADO");
    assertThat(gateway.envios(chave(id))).isEmpty();
  }

  private UUID criar(Duration validade) {
    UUID id = UUID.randomUUID();
    var mensagem = new EmailGateway.Mensagem(
        "Loja <loja@example.test>", "fila-" + id + "@example.test", "Recupere sua senha",
        "<a href=\"https://loja.example/#token=" + id + "\">Redefinir</a>",
        "https://loja.example/#token=" + id);
    var email = new EmailPendente();
    email.setId(id);
    email.setPayloadCifrado(criptografia.cifrar(mensagem));
    email.setEstado("PENDENTE");
    email.setProximaTentativa(clock.instant());
    email.setExpiraEm(clock.instant().plus(validade));
    emails.saveAndFlush(email);
    criados.add(id);
    return id;
  }

  private void executarAteTentativa(UUID id, int tentativa) {
    // A base exclusiva preserva dados de outras suítes. O job lê lotes de vinte.
    for (int lote = 0; lote < 20 && obter(id).getTentativas() < tentativa; lote++) job.executar();
    assertThat(obter(id).getTentativas()).isEqualTo(tentativa);
  }

  private EmailPendente obter(UUID id) {
    return emails.findById(id).orElseThrow();
  }

  private static String chave(UUID id) {
    return "recuperacao-senha/" + id;
  }

  private static void assertEncerrado(EmailPendente email, String estado) {
    assertThat(email.getEstado()).isEqualTo(estado);
    assertThat(email.getPayloadCifrado()).isNull();
    assertThat(email.getLeaseAte()).isNull();
    assertThat(email.getLeaseToken()).isNull();
  }

  @TestConfiguration
  static class Configuracao {
    @Bean
    @Primary
    RelogioFila relogioFila() { return new RelogioFila(); }

    @Bean
    @Primary
    GatewayFila gatewayFila() { return new GatewayFila(); }
  }

  static class RelogioFila extends Clock {
    private final AtomicReference<Instant> agora = new AtomicReference<>(INICIO);
    void definir(Instant instante) { agora.set(instante); }
    void avancar(long segundos) { agora.updateAndGet(instante -> instante.plusSeconds(segundos)); }
    @Override public ZoneId getZone() { return ZoneOffset.UTC; }
    @Override public Clock withZone(ZoneId zone) {
      return ZoneOffset.UTC.equals(zone) ? this : Clock.fixed(instant(), zone);
    }
    @Override public Instant instant() { return agora.get(); }
  }

  static class GatewayFila implements EmailGateway {
    private final Map<String, List<EnvioCapturado>> envios = new ConcurrentHashMap<>();
    private final Map<String, EmailEnvioException> falhas = new ConcurrentHashMap<>();
    @Override public boolean configurado() { return true; }
    @Override public void enviar(Mensagem mensagem, String chave) {
      envios.computeIfAbsent(chave, ignorado -> new CopyOnWriteArrayList<>()).add(
          new EnvioCapturado(mensagem, chave, TransactionSynchronizationManager.isActualTransactionActive()));
      var falha = falhas.get(chave);
      if (falha != null) throw falha;
    }
    void falhar(String chave, EmailEnvioException falha) { falhas.put(chave, falha); }
    void sucesso(String chave) { falhas.remove(chave); }
    List<EnvioCapturado> envios(String chave) { return envios.getOrDefault(chave, List.of()); }
    void limpar() { envios.clear(); falhas.clear(); }
  }

  record EnvioCapturado(EmailGateway.Mensagem mensagem, String chave, boolean transacaoAtiva) {}
}
