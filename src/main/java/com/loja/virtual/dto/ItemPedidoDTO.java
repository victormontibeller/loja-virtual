package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ItemPedidoDTO(

        Long id,

        @NotNull(message = "O ID do produto é obrigatório.")
        @Positive(message = "O ID do produto deve ser um número positivo.")
        Long produtoId,

        String descricaoProduto,

        @NotNull(message = "A quantidade é obrigatória.")
        @Min(value = 1, message = "A quantidade deve ser no mínimo 1.")
        @Max(value = 9999, message = "A quantidade deve ser no máximo 9999.")
        Integer quantidade,

        BigDecimal precoUnitario,

        BigDecimal subtotal
) {}
