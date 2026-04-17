package com.loja.virtual.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum StatusPedido {
    PENDENTE,
    CONFIRMADO,
    ENVIADO,
    ENTREGUE,
    CANCELADO;

    @JsonCreator
    public static StatusPedido from(String value) {
        if (value == null) return null;
        try {
            return StatusPedido.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            String allowed = String.join(", ",
                    java.util.Arrays.stream(StatusPedido.values()).map(Enum::name).toArray(String[]::new));
            throw new IllegalArgumentException("Status de pedido inválido: " + value + ". Valores permitidos: " + allowed);
        }
    }
}
