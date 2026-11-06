package com.loja.virtual;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.loja.virtual.config.RecuperacaoProperties;
import com.loja.virtual.gateway.EmailEnvioException;
import com.loja.virtual.gateway.EmailGateway.Mensagem;
import com.loja.virtual.gateway.ResendEmailGateway;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

class ResendEmailGatewayTest {
  private static final Instant AGORA = Instant.parse("2026-11-06T12:00:00Z");
  private static final Mensagem MENSAGEM =
      new Mensagem(
          "Loja 3D <loja@example.test>",
          "cliente@example.test",
          "Recupere sua senha",
          "<a href=\"https://loja.example/redefinir-senha#token=segredo-teste\">Redefinir</a>",
          "https://loja.example/redefinir-senha#token=segredo-teste");
  private final JsonMapper json = new JsonMapper();
  private final RecuperacaoProperties properties = new RecuperacaoProperties();
  private final AtomicInteger status = new AtomicInteger(200);
  private final AtomicInteger chamadas = new AtomicInteger();
  private final List<String> payloads = new CopyOnWriteArrayList<>();
  private final List<String> chaves = new CopyOnWriteArrayList<>();
  private final List<String> credenciais = new CopyOnWriteArrayList<>();
  private volatile String response = "{\"id\":\"49a3999c-0ce1-4ea6-ab68-afcd6dc2e794\"}";
  private volatile String retryAfter;
  private HttpServer server;
  private ExecutorService executor;
  private ResendEmailGateway gateway;

  @BeforeEach
  void setup() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    executor = Executors.newCachedThreadPool();
    server.setExecutor(executor);
    server.createContext(
        "/emails",
        exchange -> {
          try {
            chamadas.incrementAndGet();
            payloads.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            chaves.add(exchange.getRequestHeaders().getFirst("Idempotency-Key"));
            credenciais.add(exchange.getRequestHeaders().getFirst("Authorization"));
            if (retryAfter != null) exchange.getResponseHeaders().set("Retry-After", retryAfter);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Location", properties.getEndpoint());
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status.get(), body.length);
            exchange.getResponseBody().write(body);
          } finally {
            exchange.close();
          }
        });
    server.start();
    properties.setApiKey("re_test_not_real");
    properties.setRemetente("Loja 3D <loja@example.test>");
    properties.setEndpoint("http://127.0.0.1:" + server.getAddress().getPort() + "/emails");
    gateway = new ResendEmailGateway(properties, json);
  }

  @AfterEach
  void stop() {
    if (server != null) server.stop(0);
    if (executor != null) executor.shutdownNow();
  }

  @Test
  void usaContratoResendEPayloadDaFilaEstavelNosRetries() {
    gateway.enviar(MENSAGEM, "recuperacao/123");
    properties.setRemetente("Nova configuração <novo@example.test>");
    gateway.enviar(MENSAGEM, "recuperacao/123");
    assertThat(payloads).hasSize(2);
    assertThat(payloads.get(0)).isEqualTo(payloads.get(1));
    var body = json.readTree(payloads.getFirst());
    assertThat(body.path("from").asText()).isEqualTo(MENSAGEM.remetente());
    assertThat(body.path("to").get(0).asText()).isEqualTo(MENSAGEM.destinatario());
    assertThat(body.path("subject").asText()).isEqualTo(MENSAGEM.assunto());
    assertThat(body.path("html").asText()).isEqualTo(MENSAGEM.html());
    assertThat(body.path("text").asText()).isEqualTo(MENSAGEM.texto());
    assertThat(chaves).containsExactly("recuperacao/123", "recuperacao/123");
    assertThat(credenciais).containsOnly("Bearer re_test_not_real");
  }

  @Test
  void classificaFalhasTransitoriasSemVazarMensagemExterna() {
    response = "{\"name\":\"application_error\",\"message\":\"segredo-teste cliente@example.test\"}";
    retryAfter = "120";
    for (int code : List.of(408, 429, 500, 503)) {
      status.set(code);
      var erro = falhaEnvio();
      assertThat(erro.isTransitoria()).as("HTTP %s", code).isTrue();
      assertThat(erro.getRetryAfterSegundos()).isEqualTo(120);
      assertThat(erro.getCodigo()).isEqualTo("EMAIL_PROVEDOR_INDISPONIVEL");
      assertThat(erro.getMessage()).doesNotContain("segredo-teste", "cliente@example.test", "re_test");
      assertThat(erro.getCause()).isNull();
    }
  }

  @Test
  void conflitoDePayloadERejeicoesSaoPermanentesMasConcorrenciaPermiteRetry() {
    retryAfter = "90";
    response = "{\"name\":\"invalid_idempotent_request\",\"message\":\"segredo-teste\"}";
    for (int code : List.of(400, 401, 403, 404, 409, 422)) {
      status.set(code);
      var erro = falhaEnvio();
      assertThat(erro.isTransitoria()).as("HTTP %s", code).isFalse();
      assertThat(erro.getRetryAfterSegundos()).isZero();
      assertThat(erro.getCodigo()).isEqualTo("EMAIL_ENVIO_REJEITADO");
    }
    status.set(409);
    response = "{\"name\":\"concurrent_idempotent_requests\"}";
    assertThat(falhaEnvio().isTransitoria()).isTrue();
    response = "{\"name\":\"nao-reconhecido\"}";
    assertThat(falhaEnvio().isTransitoria()).isFalse();
  }

  @Test
  void interpretaRetryAfterDataEIgnoraValoresInvalidos() {
    gateway =
        new ResendEmailGateway(properties, json, HttpClient.newHttpClient(), Clock.fixed(AGORA, ZoneOffset.UTC));
    status.set(429);
    retryAfter = DateTimeFormatter.RFC_1123_DATE_TIME.format(AGORA.plusSeconds(90).atZone(ZoneOffset.UTC));
    assertThat(falhaEnvio().getRetryAfterSegundos()).isEqualTo(90);
    retryAfter = DateTimeFormatter.RFC_1123_DATE_TIME.format(AGORA.minusSeconds(10).atZone(ZoneOffset.UTC));
    assertThat(falhaEnvio().getRetryAfterSegundos()).isZero();
    for (String value : List.of("-10", "invalid", "999999999999999999999999999999")) {
      retryAfter = value;
      assertThat(falhaEnvio().getRetryAfterSegundos()).isZero();
    }
    retryAfter = "999999";
    assertThat(falhaEnvio().getRetryAfterSegundos()).isEqualTo(86400);
  }

  @Test
  void naoSegueRedirectNemConfirmaRespostaInvalida() {
    status.set(302);
    assertThat(falhaEnvio().isTransitoria()).isFalse();
    assertThat(chamadas).hasValue(1);
    status.set(200);
    for (String value : List.of("{}", "null", "<html>segredo-teste</html>", "{\"id\":42}")) {
      response = value;
      var erro = falhaEnvio();
      assertThat(erro.getCodigo()).isEqualTo("EMAIL_RESPOSTA_INVALIDA");
      assertThat(erro.isTransitoria()).isTrue();
      assertThat(erro.getCause()).isNull();
    }
  }

  @Test
  @SuppressWarnings("unchecked")
  void timeoutTemLimiteEInterrupcaoPreservaFlagSemVazamento() throws Exception {
    var client = mock(HttpClient.class);
    when(client.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
        .thenThrow(new HttpTimeoutException("segredo-teste"));
    gateway = new ResendEmailGateway(properties, json, client, Clock.systemUTC());
    var erro = falhaEnvio();
    assertThat(erro.isTransitoria()).isTrue();
    assertThat(erro.getMessage()).doesNotContain("segredo-teste");
    var request = ArgumentCaptor.forClass(HttpRequest.class);
    verify(client).send(request.capture(), any(HttpResponse.BodyHandler.class));
    assertThat(request.getValue().timeout()).contains(Duration.ofSeconds(12));
    when(client.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
        .thenThrow(new InterruptedException("segredo-teste"));
    try {
      assertThat(falhaEnvio().getCodigo()).isEqualTo("EMAIL_ENVIO_INTERROMPIDO");
      assertThat(Thread.currentThread().isInterrupted()).isTrue();
    } finally {
      Thread.interrupted();
    }
  }

  @Test
  void naoEnviaSemConfiguracaoOuComEndpointInseguro() {
    properties.setApiKey("");
    assertThat(gateway.configurado()).isFalse();
    assertThat(falhaEnvio().getCodigo()).isEqualTo("EMAIL_NAO_CONFIGURADO");
    properties.setApiKey("re_test_not_real");
    properties.setEndpoint("http://api.resend.com/emails");
    assertThat(gateway.configurado()).isFalse();
    properties.setEndpoint("https://usuario:senha@api.resend.com/emails");
    assertThat(gateway.configurado()).isFalse();
    assertThat(chamadas).hasValue(0);
  }

  private EmailEnvioException falhaEnvio() {
    return catchThrowableOfType(() -> gateway.enviar(MENSAGEM, "recuperacao/123"), EmailEnvioException.class);
  }
}
