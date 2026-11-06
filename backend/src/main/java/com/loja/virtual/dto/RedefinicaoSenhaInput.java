package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.loja.virtual.validation.SenhaBcrypt;
import jakarta.validation.constraints.*;

@JsonIgnoreProperties(ignoreUnknown = false)
public record RedefinicaoSenhaInput(
    // Validado pelo serviço para que ausente/inválido/usado tenham o mesmo código.
    String token,
    @NotBlank(message = "A senha é obrigatória.")
    @Size(min = 10, max = 72, message = "A senha deve ter entre 10 e 72 caracteres.")
    @SenhaBcrypt String password) {}
