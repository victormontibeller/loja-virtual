package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.loja.virtual.model.enums.Status;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.br.CPF;
import java.time.LocalDate;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ClienteDTO (

        Long id,

        @NotBlank(message = "O nome é obrigatório.")
        @Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres.")
        String nome,

        @NotBlank(message = "O CPF ou CNPJ é obrigatório.")
        @CPF(message = "CPF inválido.")
        String cpfCnpj,

        @Email(message = "E-mail inválido")
        @NotBlank(message = "O e-mail é obrigatório.")
        @Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres.")
        String email,

        @NotBlank(message = "O telefone é obrigatório.")
        @Size(min = 10, max = 15, message = "O telefone deve ter entre 10 e 15 caracteres.")
        String telefone,

        LocalDate dataCadastro, // Formato: "dd/MM/yyyy"

        @Past(message = "A data de nascimento deve ser no passado.")
        @NotNull(message = "A data de nascimento é obrigatória.")
        LocalDate dataNascimento, // Formato: "dd/MM/yyyy"

        @NotNull(message = "O status do cliente é obrigatório.")
        Status status, // "ATIVO", "INATIVO", "BLOQUEADO"

        @Valid
        List<EnderecoDTO> enderecos // Lista de endereços do cliente
) {}