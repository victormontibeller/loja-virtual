package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.service.LimiteEstimativaFrete;
import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LimiteEstimativaFreteTest {
  @Test
  void limitaPorOrigemEPorInstanciaELiberaNoProximoMinuto() {
    var clock = mock(Clock.class);
    when(clock.instant()).thenReturn(Instant.EPOCH);
    var limite = new LimiteEstimativaFrete(clock);
    for (int i = 0; i < 12; i++) limite.registrar("origem");
    assertThatThrownBy(() -> limite.registrar("origem")).isInstanceOfSatisfying(
        OperacaoException.class, erro -> assertThat(erro.getStatus()).isEqualTo(429));
    for (int i = 0; i < 108; i++) limite.registrar("outra-" + i);
    assertThatThrownBy(() -> limite.registrar("nova")).isInstanceOfSatisfying(
        OperacaoException.class, erro -> assertThat(erro.getCodigo()).isEqualTo("LIMITE_ESTIMATIVA_FRETE"));
    when(clock.instant()).thenReturn(Instant.EPOCH.plusSeconds(60));
    limite.registrar("origem");
  }
}
