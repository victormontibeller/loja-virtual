package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record RegisterDTO(

        @NotBlank(message = "O username é obrigatório.")
        @Size(min = 3, max = 50, message = "O username deve ter entre 3 e 50 caracteres.")
        String username,

        @NotBlank(message = "A senha é obrigatória.")
        @Size(min = 6, max = 100, message = "A senha deve ter entre 6 e 100 caracteres.")
        String password,

        /**
         * ID do Cliente a ser vinculado a esta conta.
         * Obrigatório para ROLE_USER; pode ser omitido por administradores
         * criados diretamente no banco.
         */
        @Positive(message = "O ID do cliente deve ser um número positivo.")
        Long clienteId
) {}
