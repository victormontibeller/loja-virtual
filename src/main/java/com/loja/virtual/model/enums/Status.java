package com.loja.virtual.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Status {
    ATIVO,
    INATIVO,
    BLOQUEADO;

    @JsonCreator
    public static Status from(String value) {
        if (value == null) {
            return null; // @NotNull no DTO tratará ausência
        }
        try {
            return Status.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            String allowed = String.join(", ",
                    java.util.Arrays.stream(Status.values()).map(Enum::name).toArray(String[]::new));
            throw new IllegalArgumentException("Status inválido: " + value + ". Valores permitidos: " + allowed);
        }
    }

    @JsonValue
    public String toValue() {
        return this.name(); // sempre em maiúsculas
    }
}
