package com.loja.virtual.config;

import java.time.Clock;
import org.springframework.context.annotation.*;

@Configuration
public class RecuperacaoClockConfig {
  @Bean
  public Clock recuperacaoClock() {
    return Clock.systemUTC();
  }
}
