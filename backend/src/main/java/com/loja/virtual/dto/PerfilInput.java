package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.br.CPF;

@JsonIgnoreProperties(ignoreUnknown = false)
public record PerfilInput(
    @NotBlank(message = "O nome é obrigatório.")
        @Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres.")
        String nome,
    @CPF(message = "Informe um CPF válido.")
        @Pattern(
            regexp = PerfilInput.FORMATO_CPF,
            message = "O CPF deve conter 11 dígitos ou usar o formato 000.000.000-00.")
        @Schema(
            description =
                "CPF válido, com 11 dígitos ou máscara. Persistido e retornado sem pontuação.")
        String cpf,
    @Pattern(
            regexp = PerfilInput.FORMATO_TELEFONE,
            message = "O telefone deve conter de 10 a 15 dígitos, sem pontuação.")
        String telefone) {
  static final String FORMATO_CPF = "(?:[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2})?";
  static final String FORMATO_TELEFONE = "[0-9]{10,15}";
}
