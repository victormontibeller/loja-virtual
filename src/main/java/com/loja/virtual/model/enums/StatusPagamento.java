package com.loja.virtual.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum StatusPagamento {
    PENDENTE,
    APROVADO,
    RECUSADO,
    ESTORNADO;

    @JsonCreator
    public static StatusPagamento from(String value) {
        if (value == null) return null;
        try {
            return StatusPagamento.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            String allowed = String.join(", ",
                    java.util.Arrays.stream(StatusPagamento.values()).map(Enum::name).toArray(String[]::new));
            throw new IllegalArgumentException("Status de pagamento inválido: " + value + ". Valores permitidos: " + allowed);
        }
    }
}
