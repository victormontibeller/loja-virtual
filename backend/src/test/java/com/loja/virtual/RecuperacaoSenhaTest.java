package com.loja.virtual;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.loja.virtual.config.*;
import com.loja.virtual.dto.*;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.gateway.EmailGateway;
import com.loja.virtual.model.*;
import com.loja.virtual.model.enums.Role;
import com.loja.virtual.repository.*;
import com.loja.virtual.service.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = {
    "loja.recuperacao.intervalo-ms=3600000", "loja.conciliacao-ms=3600000",
    "loja.recuperacao.chave=0000000000000000000000000000000000000000000000000000000000000000",
    "loja.recuperacao.remetente=Loja Teste <loja@example.test>"})
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(RecuperacaoSenhaTest.Config.class)
class RecuperacaoSenhaTest {
  @Autowired MockMvc mvc;
  @Autowired JsonMapper json;
  @Autowired AuthService auth;
  @Autowired RecuperacaoSenhaService service;
  @Autowired RecuperacaoSenhaTransacaoService transacoes;
  @Autowired UsuarioRepository usuarios;
  @Autowired RecuperacaoSenhaRepository recuperacoes;
  @Autowired EmailPendenteRepository emails;
  @Autowired EmailCriptografia crypto;
  @Autowired PasswordEncoder encoder;
  @Autowired JdbcTemplate jdbc;
  @Autowired TestClock clock;
  @Autowired FakeEmail fake;
  @Autowired RecuperacaoProperties config;
  @Autowired LojaProperties loja;
  static final String SENHA = "senha-original-123";
  static final String NOVA = "nova-senha-456";

  @BeforeEach void preparar() {
    clock.agora = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
    fake.habilitado = true;
    config.setChave("0".repeat(64));
    loja.setFrontendUrl("http://localhost:4200");
  }

  @Test void respostaNeutraSemEnvioSincronoETokenSomenteCifrado() throws Exception {
    var u = cliente();
    String existente = pedir(u.getUsername().toUpperCase(Locale.ROOT), ip()).getResponse().getContentAsString();
    String desconhecido = pedir(UUID.randomUUID() + "@example.test", ip()).getResponse().getContentAsString();
    assertThat(existente).isEqualTo(desconhecido);
    assertThat(json.readTree(existente).path("message").asText()).isEqualTo(RecuperacaoSenhaView.aceita().message());
    var e = email(u);
    String token = token(e);
    assertThat(token).matches("[A-Za-z0-9_-]{43}");
    assertThat(e.getPayloadCifrado()).doesNotContain(token, u.getUsername(), "redefinir-senha");
    var r = recuperacoes.findById(e.getRecuperacaoId()).orElseThrow();
    assertThat(r.getTokenHash()).hasSize(64).isNotEqualTo(token);
    assertThat(Duration.between(r.getCriadoEm(), r.getExpiraEm())).isEqualTo(Duration.ofMinutes(30));
    assertThat(fake.chamadas).isZero();
  }

  @Test void redefineRevogaSessoesENotificaSemModificarConta() throws Exception {
    var u = cliente();
    var antigo = auth.login(new LoginDTO(u.getUsername(), SENHA));
    String token = solicitar(u);
    var original = email(u);
    reset(token, NOVA, ip()).andExpect(status().isNoContent());
    mvc.perform(get("/api/me").servletPath("/api").header("Authorization", "Bearer " + antigo.accessToken()))
        .andExpect(status().isUnauthorized());
    login(u, SENHA).andExpect(status().isUnauthorized());
    login(u, NOVA).andExpect(status().isOk());
    assertThat(usuarios.findById(u.getId()).orElseThrow().getVersaoSessao()).isEqualTo(1);
    assertThat(usuarios.findById(u.getId()).orElseThrow().getUsername()).isEqualTo(u.getUsername());
    assertThat(emails.findById(original.getId()).orElseThrow().getPayloadCifrado()).isNull();
    var notificacao = emails.findAll().stream().filter(e -> e.getRecuperacaoId() == null && e.getPayloadCifrado() != null)
        .map(e -> crypto.decifrar(e.getPayloadCifrado())).filter(m -> m.destinatario().equals(u.getUsername())).findFirst().orElseThrow();
    assertThat(notificacao.texto()).contains("foi alterada").doesNotContain(NOVA, SENHA);
    reset(token, NOVA, ip()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("RECUPERACAO_INVALIDA"));
  }

  @Test void administradorSemClienteExigeDozeCaracteres() throws Exception {
    var u = usuarios.save(Usuario.builder().username(UUID.randomUUID() + "@example.test")
        .password(encoder.encode(SENHA)).role(Role.ADMIN).build());
    String token = solicitar(u);
    reset(token, "1234567890", ip()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("SENHA_INVALIDA"));
    reset(token, NOVA, ip()).andExpect(status().isNoContent());
    login(u, NOVA).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));
  }

  @Test void tokenAusenteInvalidoExpiradoEUsadoTemMesmoErro() throws Exception {
    for (String token : Arrays.asList(null, "", "invalido", "A".repeat(43))) {
      reset(token, NOVA, ip()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("RECUPERACAO_INVALIDA"));
    }
    var u = cliente();
    String token = solicitar(u);
    clock.avancar(1800);
    reset(token, NOVA, ip()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("RECUPERACAO_INVALIDA"));
    assertThat(encoder.matches(SENHA, usuarios.findById(u.getId()).orElseThrow().getPassword())).isTrue();
  }

  @Test void linksAnterioresPermanecemAteUmaRedefinicaoConcluir() throws Exception {
    var u = cliente();
    String primeiro = solicitar(u);
    clock.avancar(61);
    String segundo = solicitar(u);
    assertThat(primeiro).isNotEqualTo(segundo);
    reset(primeiro, NOVA, ip()).andExpect(status().isNoContent());
    reset(segundo, NOVA, ip()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("RECUPERACAO_INVALIDA"));
  }

  @Test void concorrenciaConsomeUmaVezMesmoTokenETokensDiferentes() throws Exception {
    for (boolean mesmo : List.of(true, false)) {
      var u = cliente();
      String a = solicitar(u);
      clock.avancar(61);
      String b = mesmo ? a : solicitar(u);
      try (var executor = Executors.newFixedThreadPool(2)) {
        var inicio = new CountDownLatch(1);
        var f1 = executor.submit(() -> consumir(inicio, a));
        var f2 = executor.submit(() -> consumir(inicio, b));
        inicio.countDown();
        assertThat(List.of(f1.get(20, TimeUnit.SECONDS), f2.get(20, TimeUnit.SECONDS))).containsExactlyInAnyOrder(204, 400);
      }
      assertThat(usuarios.findById(u.getId()).orElseThrow().getVersaoSessao()).isEqualTo(1);
    }
  }

  @Test void limitePorEmailTemIntervaloEJanelaSemBloquearLogin() throws Exception {
    var u = cliente();
    pedir(u.getUsername(), ip());
    pedir(u.getUsername(), ip());
    assertThat(quantidade(u)).isEqualTo(1);
    for (int i = 0; i < 5; i++) { clock.avancar(61); pedir(u.getUsername(), ip()); }
    assertThat(quantidade(u)).isEqualTo(5);
    login(u, SENHA).andExpect(status().isOk());
    clock.avancar(3600);
    pedir(u.getUsername(), ip());
    assertThat(quantidade(u)).isEqualTo(6);
  }

  @Test void limitesIpPersistemAposErrosENaoConfiamEmForwardedFor() throws Exception {
    String ip = ip();
    for (int i = 0; i < 20; i++) pedir(UUID.randomUUID() + "@example.test", ip);
    mvc.perform(post("/api/auth/recuperacao-senha").servletPath("/api")
        .with(r -> { r.setRemoteAddr(ip); return r; }).header("X-Forwarded-For", "192.0.2.99")
        .contentType("application/json").content(json.writeValueAsString(new RecuperacaoSenhaInput("novo@example.test"))))
        .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("LIMITE_RECUPERACAO"));
    String resetIp = ip();
    for (int i = 0; i < 30; i++) reset("invalido", NOVA, resetIp).andExpect(status().isBadRequest());
    reset("invalido", NOVA, resetIp).andExpect(status().isTooManyRequests());
    clock.avancar(901);
    reset("invalido", NOVA, resetIp).andExpect(status().isBadRequest());
  }

  @Test void semConfiguracaoOuFrontendInseguroFalhaIgualmente() throws Exception {
    var u = cliente();
    fake.habilitado = false;
    for (String email : List.of(u.getUsername(), "desconhecido@example.test")) {
      solicitarHttp(email, ip()).andExpect(status().isServiceUnavailable())
          .andExpect(jsonPath("$.code").value("RECUPERACAO_INDISPONIVEL"));
    }
    fake.habilitado = true;
    loja.setFrontendUrl("http://site-inseguro.example");
    solicitarHttp(u.getUsername(), ip()).andExpect(status().isServiceUnavailable());
    loja.setFrontendUrl("https://loja.example");
    config.setChave("");
    solicitarHttp(u.getUsername(), ip()).andExpect(status().isServiceUnavailable());
  }

  @Test void validaBytesSemConsumirTokenERejeitaCamposDesconhecidos() throws Exception {
    var u = cliente();
    String token = solicitar(u);
    reset(token, "á".repeat(37), ip()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("SENHA_INVALIDA"));
    mvc.perform(post("/api/auth/redefinicao-senha").servletPath("/api").contentType("application/json")
        .content(json.writeValueAsString(Map.of("token", token, "password", NOVA, "role", "ADMIN"))))
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("JSON_INVALIDO"));
    reset(token, "á".repeat(36), ip()).andExpect(status().isNoContent());
    login(u, "á".repeat(36)).andExpect(status().isOk());
  }

  @Test void limiteConcorrenteAutorizaUmaSolicitacao() throws Exception {
    var u = cliente();
    try (var executor = Executors.newFixedThreadPool(6)) {
      var inicio = new CountDownLatch(1);
      var futures = new ArrayList<Future<?>>();
      for (int i = 0; i < 6; i++) futures.add(executor.submit(() -> {
        inicio.await(); service.solicitar(new RecuperacaoSenhaInput(u.getUsername()), ip()); return null;
      }));
      inicio.countDown();
      for (var f : futures) f.get(20, TimeUnit.SECONDS);
    }
    assertThat(quantidade(u)).isEqualTo(1);
    assertThat(usuarios.findById(u.getId()).orElseThrow().getVersaoSessao()).isZero();
  }

  private int consumir(CountDownLatch inicio, String token) throws Exception {
    inicio.await();
    try { transacoes.redefinir(new RedefinicaoSenhaInput(token, NOVA)); return 204; }
    catch (OperacaoException e) { return e.getStatus(); }
  }
  private Usuario cliente() {
    String email = UUID.randomUUID() + "@example.test";
    auth.register(new RegisterDTO("Comprador de teste", email, SENHA));
    return usuarios.findByUsername(email).orElseThrow();
  }
  private static String ip() { return "test-" + UUID.randomUUID(); }
  private long quantidade(Usuario u) {
    return jdbc.queryForObject("select count(*) from recuperacoes_senha where usuario_id=?", Long.class, u.getId());
  }
  private String solicitar(Usuario u) throws Exception { pedir(u.getUsername(), ip()); return token(email(u)); }
  private EmailPendente email(Usuario u) {
    UUID id = jdbc.queryForObject("select e.id from emails_pendentes e join recuperacoes_senha r on r.id=e.recuperacao_id "
        + "where r.usuario_id=? order by r.criado_em desc limit 1", UUID.class, u.getId());
    return emails.findById(id).orElseThrow();
  }
  private String token(EmailPendente e) {
    String texto = crypto.decifrar(e.getPayloadCifrado()).texto();
    return texto.substring(texto.indexOf("#token=") + 7).split("\\s")[0];
  }
  private ResultActions solicitarHttp(String email, String ip) throws Exception {
    return mvc.perform(post("/api/auth/recuperacao-senha").servletPath("/api")
        .with(r -> { r.setRemoteAddr(ip); return r; }).contentType("application/json")
        .content(json.writeValueAsString(new RecuperacaoSenhaInput(email))));
  }
  private MvcResult pedir(String email, String ip) throws Exception {
    return solicitarHttp(email, ip).andExpect(status().isAccepted()).andReturn();
  }
  private ResultActions reset(String token, String password, String ip) throws Exception {
    return mvc.perform(post("/api/auth/redefinicao-senha").servletPath("/api")
        .with(r -> { r.setRemoteAddr(ip); return r; }).contentType("application/json")
        .content(json.writeValueAsString(new RedefinicaoSenhaInput(token, password))));
  }
  private ResultActions login(Usuario u, String password) throws Exception {
    return mvc.perform(post("/api/auth/login").servletPath("/api").contentType("application/json")
        .content(json.writeValueAsString(new LoginDTO(u.getUsername(), password))));
  }

  @TestConfiguration static class Config {
    @Bean @Primary TestClock testClock() { return new TestClock(); }
    @Bean @Primary FakeEmail fakeEmail() { return new FakeEmail(); }
  }
  static class TestClock extends Clock {
    volatile Instant agora = Instant.now();
    void avancar(long segundos) { agora = agora.plusSeconds(segundos); }
    @Override public ZoneId getZone() { return ZoneOffset.UTC; }
    @Override public Clock withZone(ZoneId zone) { return this; }
    @Override public Instant instant() { return agora; }
  }
  static class FakeEmail implements EmailGateway {
    boolean habilitado = true;
    int chamadas;
    @Override public boolean configurado() { return habilitado; }
    @Override public void enviar(Mensagem m, String chave) { chamadas++; }
  }
}
