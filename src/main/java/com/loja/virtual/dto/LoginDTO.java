package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = false)
public record LoginDTO(

        @NotBlank(message = "O username é obrigatório.")
        String username,

        @NotBlank(message = "A senha é obrigatória.")
        String password
) {}

