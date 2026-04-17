package com.loja.virtual.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum FormaPagamento {
    CARTAO_CREDITO,
    CARTAO_DEBITO,
    BOLETO,
    PIX;

    @JsonCreator
    public static FormaPagamento from(String value) {
        if (value == null) return null;
        try {
            return FormaPagamento.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            String allowed = String.join(", ",
                    java.util.Arrays.stream(FormaPagamento.values()).map(Enum::name).toArray(String[]::new));
            throw new IllegalArgumentException("Forma de pagamento inválida: " + value + ". Valores permitidos: " + allowed);
        }
    }
}
