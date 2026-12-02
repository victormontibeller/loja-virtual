package com.loja.virtual.service;

import com.loja.virtual.exception.OperacaoException;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LimiteEstimativaFrete {
  private static final int POR_IP = 12;
  private static final int POR_INSTANCIA = 120;
  private final Clock clock;
  private final Map<String, Integer> consultasPorIp = new HashMap<>();
  private long minuto;
  private int consultas;

  public synchronized void registrar(String ip) {
    long atual = clock.instant().getEpochSecond() / 60;
    if (atual != minuto) {
      minuto = atual;
      consultas = 0;
      consultasPorIp.clear();
    }
    int quantidade = consultasPorIp.getOrDefault(ip, 0);
    if (quantidade >= POR_IP || consultas >= POR_INSTANCIA)
      throw new OperacaoException(429, "LIMITE_ESTIMATIVA_FRETE",
          "Muitas consultas de frete. Aguarde um minuto e tente novamente.");
    consultasPorIp.put(ip, quantidade + 1);
    consultas++;
  }
}
