package com.loja.virtual.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum TipoEndereco {
  ENTREGA,
  COBRANCA;

  @JsonCreator
  public static TipoEndereco from(String value) {
    if (value == null) {
      return null; // @NotNull no DTO tratará ausência
    }
    try {
      return TipoEndereco.valueOf(value.trim().toUpperCase());
    } catch (IllegalArgumentException ex) {
      String allowed =
          String.join(
              ", ",
              java.util.Arrays.stream(TipoEndereco.values())
                  .map(Enum::name)
                  .toArray(String[]::new));
      throw new IllegalArgumentException(
          "Status inválido: " + value + ". Valores permitidos: " + allowed);
    }
  }

  @JsonValue
  public String toValue() {
    return this.name(); // sempre em maiúsculas
  }
}
