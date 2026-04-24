package com.loja.virtual.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginDTO(

        @NotBlank(message = "O username é obrigatório.")
        String username,

        @NotBlank(message = "A senha é obrigatória.")
        String password
) {}

