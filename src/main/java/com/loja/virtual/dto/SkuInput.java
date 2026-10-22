package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.loja.virtual.model.Modalidade;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = false)
public record SkuInput(
    @Positive(message = "O ID do SKU deve ser maior que zero.") Long id,
    @PositiveOrZero(message = "A versão do SKU deve ser maior ou igual a zero.")
        @Schema(
            description =
                "Versão do SKU retornada no GET administrativo; obrigatória para SKU existente (com"
                    + " id) e omitida para novo SKU. Alterações de estoque/reserva também invalidam"
                    + " versões anteriores.")
        Long versao,
    @NotBlank(message = "O código do SKU é obrigatório.")
        @Size(max = 100, message = "O código do SKU deve ter no máximo 100 caracteres.")
        String codigo,
    @NotBlank(message = "O material é obrigatório.")
        @Size(max = 100, message = "O material deve ter no máximo 100 caracteres.")
        String material,
    @NotBlank(message = "A cor é obrigatória.")
        @Size(max = 100, message = "A cor deve ter no máximo 100 caracteres.")
        String cor,
    @NotBlank(message = "O tamanho é obrigatório.")
        @Size(max = 100, message = "O tamanho deve ter no máximo 100 caracteres.")
        String tamanho,
    @NotNull(message = "O preço é obrigatório.")
        @Positive(message = "O preço deve ser maior que zero.")
        @Digits(
            integer = 10,
            fraction = 2,
            message = "O preço deve ter no máximo 10 dígitos inteiros e 2 casas decimais.")
        BigDecimal preco,
    @NotNull(message = "A modalidade é obrigatória.") Modalidade modalidade,
    boolean ativo,
    @Min(value = 0, message = "O estoque deve ser maior ou igual a zero.") int estoque,
    @Min(value = 0, message = "O limite de unidades pendentes deve ser maior ou igual a zero.")
        int limitePendentes,
    @Min(value = 1, message = "O limite por pedido deve ser de pelo menos 1 unidade.")
        @Max(value = 100, message = "O limite por pedido deve ser de no máximo 100 unidades.")
        int limitePorPedido,
    @Min(value = 0, message = "O prazo de produção deve ser maior ou igual a zero.")
        @Max(value = 90, message = "O prazo de produção deve ser de no máximo 90 dias.")
        int prazoProducao,
    @Min(value = 1, message = "O peso deve ser de pelo menos 1 grama.")
        @Max(value = 30000, message = "O peso deve ser de no máximo 30000 gramas.")
        int pesoGramas,
    @Min(value = 1, message = "O comprimento deve ser de pelo menos 1 cm.")
        @Max(value = 100, message = "O comprimento deve ser de no máximo 100 cm.")
        int comprimentoCm,
    @Min(value = 1, message = "A largura deve ser de pelo menos 1 cm.")
        @Max(value = 100, message = "A largura deve ser de no máximo 100 cm.")
        int larguraCm,
    @Min(value = 1, message = "A altura deve ser de pelo menos 1 cm.")
        @Max(value = 100, message = "A altura deve ser de no máximo 100 cm.")
        int alturaCm) {}
