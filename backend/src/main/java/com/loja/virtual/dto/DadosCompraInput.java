package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.hibernate.validator.constraints.br.CPF;

@JsonIgnoreProperties(ignoreUnknown = false)
public record DadosCompraInput(
    @NotBlank(message = "O CPF é obrigatório.")
        @CPF(message = "Informe um CPF válido.")
        @Pattern(regexp = PerfilInput.FORMATO_CPF,
            message = "O CPF deve conter 11 dígitos ou usar o formato 000.000.000-00.")
        String cpf,
    @NotBlank(message = "O telefone é obrigatório.")
        @Pattern(regexp = PerfilInput.FORMATO_TELEFONE,
            message = "O telefone deve conter de 10 a 15 dígitos, sem pontuação.")
        String telefone) {}
