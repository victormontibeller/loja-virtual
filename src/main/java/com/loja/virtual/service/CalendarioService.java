package com.loja.virtual.service;

import com.loja.virtual.config.LojaProperties;
import java.time.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CalendarioService {
  private final LojaProperties config;

  public LocalDate hoje() {
    return LocalDate.now(ZoneId.of("America/Sao_Paulo"));
  }

  public LocalDate somarUteis(LocalDate data, int dias) {
    while (dias > 0) {
      data = data.plusDays(1);
      if (data.getDayOfWeek() != DayOfWeek.SATURDAY
          && data.getDayOfWeek() != DayOfWeek.SUNDAY
          && !config.getFeriados().contains(data.toString())) dias--;
    }
    return data;
  }

  public LocalDate entrega(int producao, int transito) {
    return somarUteis(hoje(), producao).plusDays(transito);
  }
}
