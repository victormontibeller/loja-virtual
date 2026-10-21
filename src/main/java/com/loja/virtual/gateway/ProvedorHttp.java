package com.loja.virtual.gateway;

import com.loja.virtual.exception.OperacaoException;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class ProvedorHttp {
  private final JsonMapper json;
  private final HttpClient http =
      HttpClient.newBuilder()
          .connectTimeout(Duration.ofSeconds(5))
          .followRedirects(HttpClient.Redirect.NEVER)
          .build();

  public JsonNode executar(String method, String url, String token, String key, Object body) {
    try {
      var b =
          HttpRequest.newBuilder(URI.create(url))
              .timeout(Duration.ofSeconds(12))
              .header("Accept", "application/json")
              .header("Authorization", "Bearer " + token);
      if (key != null) b.header("X-Idempotency-Key", key);
      if (body != null) b.header("Content-Type", "application/json");
      b.method(
          method,
          body == null
              ? HttpRequest.BodyPublishers.noBody()
              : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
      var response = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() < 200 || response.statusCode() >= 300)
        throw OperacaoException.indisponivel("PROVEDOR_INDISPONIVEL");
      return response.body().isBlank() ? json.createObjectNode() : json.readTree(response.body());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw OperacaoException.indisponivel("PROVEDOR_INDISPONIVEL");
    } catch (Exception e) {
      throw OperacaoException.indisponivel("PROVEDOR_INDISPONIVEL");
    }
  }
}
