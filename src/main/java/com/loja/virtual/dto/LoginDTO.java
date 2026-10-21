package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.loja.virtual.validation.SenhaBcrypt;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record LoginDTO(
    @NotBlank(message = "O email é obrigatório.") @Email(message = "Informe um email válido.")
        String email,
    @NotBlank(message = "A senha é obrigatória.")
        @Size(max = 72, message = "A senha deve ter no máximo 72 caracteres.")
        @SenhaBcrypt
        @Schema(
            description =
                "Máximo de 72 bytes UTF-8; caracteres acentuados e emojis ocupam mais de um byte.")
        String password) {}
