package com.loja.virtual.service;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.model.EventoPagamento;
import com.loja.virtual.repository.EventoPagamentoRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WebhookService {
  private final LojaProperties config;
  private final EventoPagamentoRepository eventos;

  private static OperacaoException assinaturaInvalida() {
    return new OperacaoException(401, "ASSINATURA_INVALIDA", "Notificação não autenticada.");
  }

  @Transactional
  public void receber(String id, String requestId, String assinatura) {
    String secret = config.getMercadoPago().getWebhookSecret();
    if (secret.isBlank()) throw OperacaoException.indisponivel("WEBHOOK_NAO_CONFIGURADO");
    try {
      if (id == null
          || !id.matches("[A-Za-z0-9_-]{1,100}")
          || requestId == null
          || !requestId.matches("[A-Za-z0-9_-]{1,150}")
          || assinatura == null) throw assinaturaInvalida();
      var partes = new HashMap<String, String>();
      for (String parte : assinatura.split(",")) {
        var kv = parte.trim().split("=", 2);
        if (kv.length == 2) partes.put(kv[0], kv[1]);
      }
      String ts = partes.get("ts");
      long timestamp = Long.parseLong(ts);
      if (timestamp > 100000000000L) timestamp /= 1000;
      if (Math.abs(Instant.now().getEpochSecond() - timestamp) > 600) throw assinaturaInvalida();
      String manifesto =
          "id:" + id.toLowerCase(Locale.ROOT) + ";request-id:" + requestId + ";ts:" + ts + ";";
      var mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      if (!MessageDigest.isEqual(
          mac.doFinal(manifesto.getBytes(StandardCharsets.UTF_8)),
          HexFormat.of().parseHex(partes.get("v1")))) throw assinaturaInvalida();
    } catch (Exception e) {
      throw assinaturaInvalida();
    }
    String chave = CarrinhoService.hash(id + "|" + requestId + "|" + assinatura);
    if (eventos.existsByChave(chave)) return;
    var evento = new EventoPagamento();
    evento.setChave(chave);
    evento.setExternoId(id);
    evento.setRecebidoEm(Instant.now());
    evento.setProximaTentativa(Instant.now());
    eventos.save(evento);
  }
}
