package com.loja.virtual.gateway;

import com.loja.virtual.config.RecuperacaoProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ResendEmailGateway implements EmailGateway {
  private final RecuperacaoProperties properties;
  private final JsonMapper json;
  private final HttpClient http;
  private final Clock clock;

  @Autowired
  public ResendEmailGateway(RecuperacaoProperties properties, JsonMapper json) {
    this(
        properties,
        json,
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build(),
        Clock.systemUTC());
  }

  public ResendEmailGateway(
      RecuperacaoProperties properties, JsonMapper json, HttpClient http, Clock clock) {
    this.properties = properties;
    this.json = json;
    this.http = http;
    this.clock = clock;
  }

  @Override
  public boolean configurado() {
    return preenchido(properties.getApiKey())
        && preenchido(properties.getRemetente())
        && endpointValido(properties.getEndpoint());
  }

  @Override
  public void enviar(Mensagem mensagem, String chave) {
    if (!configurado()) throw falha("EMAIL_NAO_CONFIGURADO", false, 0);
    if (mensagem == null
        || !preenchido(mensagem.remetente())
        || !preenchido(mensagem.destinatario())
        || !preenchido(mensagem.assunto())
        || !preenchido(mensagem.html())
        || !preenchido(mensagem.texto())
        || !preenchido(chave)
        || chave.length() > 256
        || chave.indexOf('\r') >= 0
        || chave.indexOf('\n') >= 0) {
      throw falha("EMAIL_COMANDO_INVALIDO", false, 0);
    }
    try {
      var payload = new LinkedHashMap<String, Object>();
      payload.put("from", mensagem.remetente());
      payload.put("to", List.of(mensagem.destinatario()));
      payload.put("subject", mensagem.assunto());
      payload.put("html", mensagem.html());
      payload.put("text", mensagem.texto());
      var request =
          HttpRequest.newBuilder(URI.create(properties.getEndpoint()))
              .timeout(Duration.ofSeconds(12))
              .header("Accept", "application/json")
              .header("Content-Type", "application/json")
              .header("Authorization", "Bearer " + properties.getApiKey())
              .header("Idempotency-Key", chave)
              .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload)))
              .build();
      var response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      int status = response.statusCode();
      if (status >= 200 && status < 300) {
        if (!respostaValida(response.body())) throw falha("EMAIL_RESPOSTA_INVALIDA", true, 0);
        return;
      }
      boolean transitoria =
          status == 408
              || status == 429
              || (status >= 500 && status < 600)
              || (status == 409 && concorrente(response.body()));
      throw falha(
          transitoria ? "EMAIL_PROVEDOR_INDISPONIVEL" : "EMAIL_ENVIO_REJEITADO",
          transitoria,
          transitoria
              ? retryAfter(response.headers().firstValue("Retry-After").orElse(null))
              : 0);
    } catch (EmailEnvioException e) {
      throw e;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw falha("EMAIL_ENVIO_INTERROMPIDO", true, 0);
    } catch (IOException e) {
      throw falha("EMAIL_PROVEDOR_INDISPONIVEL", true, 0);
    } catch (RuntimeException e) {
      throw falha("EMAIL_COMANDO_INVALIDO", false, 0);
    }
  }

  private boolean respostaValida(String body) {
    try {
      var id = json.readTree(body).path("id");
      return id.isTextual() && id.asText().matches("[A-Za-z0-9_-]{1,100}");
    } catch (RuntimeException e) {
      return false;
    }
  }

  private boolean concorrente(String body) {
    try {
      return "concurrent_idempotent_requests".equals(json.readTree(body).path("name").asText());
    } catch (RuntimeException e) {
      return false;
    }
  }

  private long retryAfter(String value) {
    if (value == null || value.length() > 100) return 0;
    try {
      if (value.matches("[0-9]+")) return Math.min(86400, Long.parseLong(value));
      var data = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
      var espera = Duration.between(clock.instant(), data);
      if (espera.isNegative() || espera.isZero()) return 0;
      return Math.min(86400, espera.getSeconds() + (espera.getNano() == 0 ? 0 : 1));
    } catch (RuntimeException e) {
      return 0;
    }
  }

  private static boolean preenchido(String value) {
    return value != null && !value.isBlank();
  }

  private static boolean endpointValido(String value) {
    try {
      var uri = URI.create(value);
      if (uri.getHost() == null || uri.getUserInfo() != null || uri.getFragment() != null) return false;
      if ("https".equals(uri.getScheme())) return true;
      // HTTP is only useful for controlled local tests, never for external credentials.
      return "http".equals(uri.getScheme())
          && List.of("127.0.0.1", "localhost", "[::1]").contains(uri.getHost());
    } catch (RuntimeException e) {
      return false;
    }
  }

  private static EmailEnvioException falha(String codigo, boolean transitoria, long retryAfter) {
    return new EmailEnvioException(codigo, transitoria, retryAfter);
  }
}
