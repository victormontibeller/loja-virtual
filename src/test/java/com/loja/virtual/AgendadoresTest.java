package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.loja.virtual.config.AgendadoresConfig;
import com.loja.virtual.gateway.EmailGateway;
import com.loja.virtual.service.EmailCriptografia;
import com.loja.virtual.service.EmailFilaService;
import com.loja.virtual.service.EmailJob;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

class AgendadoresTest {
  @Test
  void envioBloqueadoNaoImpedeOAgendadorFinanceiro() throws Exception {
    var envioIniciado = new CountDownLatch(1);
    var liberarEnvio = new CountDownLatch(1);
    var financeiroExecutou = new CountDownLatch(1);
    var fila = mock(EmailFilaService.class);
    var criptografia = mock(EmailCriptografia.class);
    var gateway = mock(EmailGateway.class);
    var id = UUID.randomUUID();
    var envio = new EmailFilaService.Envio(id, UUID.randomUUID(), "cifrado-de-teste");
    var mensagem = new EmailGateway.Mensagem(
        "teste@example.test", "destino@example.test", "Teste", "<p>Teste</p>", "Teste");
    when(gateway.configurado()).thenReturn(true);
    when(criptografia.configurada()).thenReturn(true);
    when(criptografia.decifrar(envio.payloadCifrado())).thenReturn(mensagem);
    when(fila.proximos()).thenReturn(List.of(id));
    when(fila.iniciar(id)).thenReturn(Optional.of(envio), Optional.empty());
    doAnswer(invocation -> {
      envioIniciado.countDown();
      try {
        if (!liberarEnvio.await(10, TimeUnit.SECONDS))
          throw new IllegalStateException("O teste não liberou o envio controlado.");
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
      return null;
    }).when(gateway).enviar(mensagem, envio.chave());

    var contexto = new AnnotationConfigApplicationContext();
    try {
      contexto.getEnvironment().getPropertySources().addFirst(
          new MapPropertySource("intervalo-controlado", Map.of("loja.recuperacao.intervalo-ms", "10")));
      contexto.register(AgendadoresConfig.class, AgendamentoControlado.class);
      contexto.registerBean(EmailJob.class, () -> new EmailJob(fila, criptografia, gateway));
      contexto.registerBean(TrabalhoFinanceiro.class,
          () -> new TrabalhoFinanceiro(envioIniciado, liberarEnvio, financeiroExecutou));
      contexto.refresh();

      assertThat(envioIniciado.await(5, TimeUnit.SECONDS)).as("EmailJob iniciou o envio").isTrue();
      assertThat(financeiroExecutou.await(5, TimeUnit.SECONDS))
          .as("scheduler padrão executou enquanto o HTTP de email estava bloqueado")
          .isTrue();
      assertThat(liberarEnvio.getCount()).as("envio ainda não foi liberado").isEqualTo(1);
    } finally {
      liberarEnvio.countDown();
      contexto.close();
    }
  }

  @TestConfiguration(proxyBeanMethods = false)
  @EnableScheduling
  static class AgendamentoControlado {}

  static class TrabalhoFinanceiro {
    private final CountDownLatch envioIniciado;
    private final CountDownLatch liberarEnvio;
    private final CountDownLatch executou;

    TrabalhoFinanceiro(CountDownLatch envioIniciado, CountDownLatch liberarEnvio,
        CountDownLatch executou) {
      this.envioIniciado = envioIniciado;
      this.liberarEnvio = liberarEnvio;
      this.executou = executou;
    }

    @Scheduled(fixedDelay = 10)
    public void executar() {
      if (envioIniciado.getCount() == 0 && liberarEnvio.getCount() == 1) executou.countDown();
    }
  }
}
