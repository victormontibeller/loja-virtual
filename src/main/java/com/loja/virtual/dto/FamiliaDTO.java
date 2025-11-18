package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.loja.virtual.model.enums.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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

        @NotNull(message = "O status do produto é obrigatório.")
        Status status, // "ATIVO", "INATIVO", "BLOQUEADO"

        Long paiId, // Família pai do produto

        List<FamiliaDTO> filhos // Lista de famílias filhas do produto
)   {}
