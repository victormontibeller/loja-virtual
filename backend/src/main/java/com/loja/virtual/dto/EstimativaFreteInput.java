package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

@JsonIgnoreProperties(ignoreUnknown = false)
public record EstimativaFreteInput(
    @NotNull(message = "O CEP é obrigatório.")
        @Pattern(regexp = "[0-9]{8}", message = "O CEP deve conter 8 dígitos, sem pontuação.")
        String cep,
    @NotNull(message = "O SKU é obrigatório.")
        @Positive(message = "O ID do SKU deve ser maior que zero.")
        Long skuId,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        @Min(value = 1, message = "A quantidade deve ser de pelo menos 1 unidade.")
        @Max(value = 100, message = "A quantidade deve ser de no máximo 100 unidades.")
        int quantidade) {}
