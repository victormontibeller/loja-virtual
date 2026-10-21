package com.loja.virtual.gateway;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.exception.OperacaoException;
import java.math.*;
import java.net.URI;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MercadoPagoGateway implements PagamentoGateway {
  private final LojaProperties properties;
  private final ProvedorHttp http;

  public boolean configurado() {
    var c = properties.getMercadoPago();
    return !c.getToken().isBlank()
        && !c.getWebhookSecret().isBlank()
        && !c.getRecebedorId().isBlank();
  }

  private void verificar() {
    if (!configurado()) throw OperacaoException.indisponivel("PAGAMENTO_NAO_CONFIGURADO");
  }

  public Criado criar(Comando c) {
    verificar();
    var cfg = properties.getMercadoPago();
    long segundos = Duration.between(Instant.now(), c.expiraEm()).toSeconds();
    if (segundos < 1)
      throw OperacaoException.conflito("RESERVA_EXPIRADA", "A reserva expirou. Refaça o checkout.");
    String retorno = properties.getFrontendUrl() + "/conta/pedidos/" + c.pedidoId();
    var body = new LinkedHashMap<String, Object>();
    body.put("type", "online");
    body.put("processing_mode", "manual");
    body.put("total_amount", c.total().toPlainString());
    body.put("external_reference", c.referencia());
    body.put("expiration_time", Duration.ofMinutes(properties.getReservaMinutos()).toString());
    body.put("payer", Map.of("email", c.email()));
    body.put(
        "items",
        c.itens().stream()
            .map(
                i ->
                    Map.of(
                        "title",
                        i.titulo(),
                        "quantity",
                        i.quantidade(),
                        "unit_price",
                        i.preco().toPlainString()))
            .toList());
    body.put(
        "config",
        Map.of(
            "online",
            Map.of(
                "success_url",
                retorno,
                "failure_url",
                retorno,
                "pending_url",
                retorno,
                "auto_return",
                "all"),
            "payment_method",
            Map.of(
                "not_allowed_types",
                List.of(
                    "ticket", "atm", "account_money", "digital_currency", "consumer_credits"))));
    var response =
        http.executar(
            "POST", cfg.getBaseUrl() + "/v1/orders", cfg.getToken(), c.referencia(), body);
    String id = response.path("id").asText(), url = response.path("checkout_url").asText();
    if (!id.matches("[A-Za-z0-9_-]{1,100}") || !urlValida(url))
      throw OperacaoException.indisponivel("RESPOSTA_PAGAMENTO_INVALIDA");
    return new Criado(id, url);
  }

  private boolean urlValida(String url) {
    try {
      var u = URI.create(url);
      String h = u.getHost();
      return "https".equals(u.getScheme())
          && h != null
          && (h.equals("mercadopago.com.br") || h.endsWith(".mercadopago.com.br"));
    } catch (Exception e) {
      return false;
    }
  }

  public Situacao consultar(String id) {
    verificar();
    if (id == null || !id.matches("[A-Za-z0-9_-]{1,100}"))
      throw OperacaoException.invalida("Identificador de pagamento inválido.");
    var cfg = properties.getMercadoPago();
    var n = http.executar("GET", cfg.getBaseUrl() + "/v1/orders/" + id, cfg.getToken(), null, null);
    try {
      return new Situacao(
          n.path("id").asText(),
          n.path("external_reference").asText(),
          n.path("user_id").asText(),
          n.path("currency").asText(),
          new BigDecimal(n.path("total_amount").asText()),
          new BigDecimal(n.path("total_paid_amount").asText("0")),
          n.path("status").asText(),
          n.path("live_mode").asBoolean(!id.startsWith("ORDTST")));
    } catch (Exception e) {
      throw OperacaoException.indisponivel("RESPOSTA_PAGAMENTO_INVALIDA");
    }
  }

  public void reembolsar(String id, String chave) {
    verificar();
    if (id == null || !id.matches("[A-Za-z0-9_-]{1,100}"))
      throw OperacaoException.invalida("Identificador de pagamento inválido.");
    var cfg = properties.getMercadoPago();
    http.executar(
        "POST", cfg.getBaseUrl() + "/v1/orders/" + id + "/refund", cfg.getToken(), chave, Map.of());
  }
}
