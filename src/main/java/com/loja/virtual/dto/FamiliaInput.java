package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record FamiliaInput(
    @NotBlank(message = "O código da família é obrigatório.")
        @Size(max = 100, message = "O código da família deve ter no máximo 100 caracteres.")
        String codigo,
    @NotBlank(message = "A descrição da família é obrigatória.")
        @Size(max = 255, message = "A descrição da família deve ter no máximo 255 caracteres.")
        String descricao,
    boolean ativo) {}
