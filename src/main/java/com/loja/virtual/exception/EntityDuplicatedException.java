package com.loja.virtual.exception;

/** Duplicidade de negócio com o mesmo contrato seguro dos conflitos de persistência. */
public class EntityDuplicatedException extends OperacaoException {
  public EntityDuplicatedException() {
    super(409, "CONFLITO", "Registro duplicado ou operação em conflito.");
  }
}
