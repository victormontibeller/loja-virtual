package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ItemInput(
    @NotNull(message = "O SKU é obrigatório.")
        @Positive(message = "O ID do SKU deve ser maior que zero.")
        Long skuId,
    @Min(value = 1, message = "A quantidade deve ser de pelo menos 1 unidade.")
        @Max(value = 100, message = "A quantidade deve ser de no máximo 100 unidades.")
        int quantidade) {}
