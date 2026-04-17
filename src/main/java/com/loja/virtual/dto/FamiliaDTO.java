package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.loja.virtual.model.enums.Status;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = false)
public record FamiliaDTO (

        Long id,

        @NotBlank(message = "O código é obrigatório.")
        @Size(min = 3, max = 100, message = "O código deve ter entre 3 e 100 caracteres.")
        String codigo,

        @NotBlank(message = "A descrição é obrigatória.")
        @Size(min = 5, max = 255, message = "A descrição deve ter entre 5 e 255 caracteres.")
        String descricao,

        LocalDate dataCadastro, // Formato: "dd/MM/yyyy"

        @NotNull(message = "O status da família é obrigatório.")
        Status status, // "ATIVO", "INATIVO", "BLOQUEADO"

        @Positive(message = "O ID da família pai deve ser um número positivo.")
        Long paiId, // Família pai

        @Valid
        List<FamiliaDTO> filhos // Lista de famílias filhas
)   {}
