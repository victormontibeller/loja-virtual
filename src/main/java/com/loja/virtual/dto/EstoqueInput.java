package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

@JsonIgnoreProperties(ignoreUnknown = false)
public record EstoqueInput(
    @Min(value = 0, message = "O estoque deve ser maior ou igual a zero.") int estoque,
    @NotNull(message = "A versão do SKU é obrigatória.")
        @PositiveOrZero(message = "A versão do SKU deve ser maior ou igual a zero.")
        @Schema(
            description =
                "Versão atual do SKU, obtida no GET administrativo. Obrigatória; uma versão"
                    + " obsoleta retorna 409 EDICAO_DESATUALIZADA sem alterar o saldo.")
        Long versao) {}
