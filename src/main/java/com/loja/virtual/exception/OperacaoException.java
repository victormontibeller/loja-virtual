package com.loja.virtual.exception;

import lombok.Getter;

@Getter
public class OperacaoException extends RuntimeException {
  private final int status;
  private final String codigo;

  public OperacaoException(int status, String codigo, String message) {
    super(message);
    this.status = status;
    this.codigo = codigo;
  }

  public static OperacaoException invalida(String message) {
    return new OperacaoException(400, "INVALIDO", message);
  }

  public static OperacaoException conflito(String codigo, String message) {
    return new OperacaoException(409, codigo, message);
  }

  public static OperacaoException indisponivel(String codigo) {
    return new OperacaoException(
        503, codigo, "Serviço temporariamente indisponível. Tente novamente mais tarde.");
  }
}
