package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.loja.virtual.model.enums.Status;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ProdutoDTO (


        Long id,

        @NotBlank(message = "O código é obrigatório.")
        @Size(min = 3, max = 100, message = "O código deve ter entre 3 e 100 caracteres.")
        String codigo,

        @NotBlank(message = "A descrição é obrigatória.")
        @Size(min = 5, max = 255, message = "A descrição deve ter entre 5 e 255 caracteres.")
        String descricao,

        @NotNull(message = "O preço é obrigatório.")
        @Positive(message = "O preço deve ser maior que zero.")
        @Digits(integer = 10, fraction = 2, message = "O preço deve ter no máximo 10 dígitos inteiros e 2 decimais.")
        BigDecimal preco,

        LocalDate dataCadastro, // Formato: "dd/MM/yyyy"

        @NotNull(message = "O status do produto é obrigatório.")
        Status status, // "ATIVO", "INATIVO", "BLOQUEADO"

        @NotNull(message = "O ID da família do produto é obrigatório.")
        @Positive(message = "O ID da família deve ser um número positivo.")
        Long familiaId // Família do produto
) {}
