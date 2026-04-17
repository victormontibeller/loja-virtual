package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.loja.virtual.model.enums.Status;
import com.loja.virtual.model.enums.TipoEndereco;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = false)
public record EnderecoDTO (

        Long id,

        @NotBlank(message = "O logradouro é obrigatório.")
        @Size(min = 3, max = 150, message = "O logradouro deve ter entre 3 e 150 caracteres.")
        String logradouro,

        @NotBlank(message = "O número é obrigatório.")
        @Size(max = 10, message = "O número deve ter no máximo 10 caracteres.")
        String numero,

        @Size(max = 100, message = "O complemento deve ter no máximo 100 caracteres.")
        String complemento,

        @NotBlank(message = "O bairro é obrigatório.")
        @Size(min = 3, max = 100, message = "O bairro deve ter entre 3 e 100 caracteres.")
        String bairro,

        @NotBlank(message = "A cidade é obrigatória.")
        @Size(min = 2, max = 100, message = "A cidade deve ter entre 2 e 100 caracteres.")
        String cidade,

        @NotBlank(message = "O estado é obrigatório.")
        @Size(min = 2, max = 2, message = "O estado deve ter 2 letras (UF).")
        @Pattern(regexp = "[A-Z]{2}", message = "O estado deve conter apenas 2 letras maiúsculas (ex: SP, RJ).")
        String estado,

        @NotBlank(message = "O CEP é obrigatório.")
        @Pattern(regexp = "\\d{5}-\\d{3}", message = "O CEP deve estar no formato 00000-000.")
        String cep,

        LocalDate dataCadastro, // Formato: "dd/MM/yyyy"

        @NotNull(message = "O status do endereço é obrigatório.")
        Status status, // "ATIVO", "INATIVO", "BLOQUEADO"

        @NotNull(message = "O tipo de endereço é obrigatório.")
        TipoEndereco tipo, // "ENTREGA" ou "COBRANCA"

        @NotNull(message = "O ID do cliente é obrigatório.")
        @Positive(message = "O ID do cliente deve ser um número positivo.")
        Long clienteId
)  {}