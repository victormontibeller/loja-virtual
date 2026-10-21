package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.loja.virtual.validation.SenhaBcrypt;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record RegisterDTO(
    @NotBlank(message = "O nome é obrigatório.")
        @Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres.")
        String nome,
    @NotBlank(message = "O email é obrigatório.")
        @Email(message = "Informe um email válido.")
        @Size(max = 150, message = "O email deve ter no máximo 150 caracteres.")
        String email,
    @NotBlank(message = "A senha é obrigatória.")
        @Size(min = 10, max = 72, message = "A senha deve ter entre 10 e 72 caracteres.")
        @SenhaBcrypt
        @Schema(
            description =
                "Máximo de 72 bytes UTF-8; caracteres acentuados e emojis ocupam mais de um byte.")
        String password) {}
