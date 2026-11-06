package com.loja.virtual.exception;

/** Recurso solicitado ausente ou inacessível ao proprietário; não revela sua existência. */
public class EntityNotFoundException extends OperacaoException {
  public EntityNotFoundException() {
    super(404, "NAO_ENCONTRADO", "Recurso não encontrado.");
  }
}
