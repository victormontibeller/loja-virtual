package com.loja.virtual.config;

import org.springframework.context.annotation.*;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

@Configuration
public class AgendadoresConfig {
  @Bean
  @Primary
  public ThreadPoolTaskScheduler taskScheduler() {
    return agendador("loja-conciliacao-");
  }

  @Bean
  public ThreadPoolTaskScheduler emailTaskScheduler() {
    return agendador("loja-email-");
  }

  private static ThreadPoolTaskScheduler agendador(String prefixo) {
    var scheduler = new ThreadPoolTaskScheduler();
    scheduler.setPoolSize(1);
    scheduler.setThreadNamePrefix(prefixo);
    return scheduler;
  }
}
