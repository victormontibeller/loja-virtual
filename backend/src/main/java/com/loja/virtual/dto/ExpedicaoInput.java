package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ExpedicaoInput(
    @NotBlank(message = "O código de rastreamento é obrigatório.")
        @Pattern(
            regexp = "[A-Z]{2}[0-9]{9}[A-Z]{2}",
            message =
                "O código de rastreamento deve conter duas letras maiúsculas, nove dígitos e duas"
                    + " letras maiúsculas.")
        String rastreamento) {}
