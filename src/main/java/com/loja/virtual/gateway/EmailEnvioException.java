package com.loja.virtual.gateway;

import lombok.Getter;

@Getter
public class EmailEnvioException extends RuntimeException {
  private final String codigo;
  private final boolean transitoria;
  private final long retryAfterSegundos;

  public EmailEnvioException(String codigo, boolean transitoria, long retryAfterSegundos) {
    super("Não foi possível concluir o envio do email.");
    this.codigo = codigo;
    this.transitoria = transitoria;
    this.retryAfterSegundos = Math.max(0, retryAfterSegundos);
  }
}
