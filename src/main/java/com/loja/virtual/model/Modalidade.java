package com.loja.virtual.model;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum Modalidade {
  PRONTA_ENTREGA,
  ENCOMENDA;

  @JsonCreator
  public static Modalidade parse(String value) {
    if (value == null) return null;
    return valueOf(value.toUpperCase(java.util.Locale.ROOT));
  }
}
