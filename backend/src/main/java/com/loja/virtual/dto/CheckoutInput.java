package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = false)
public record CheckoutInput(
    @NotBlank(message = "A cotação é obrigatória.") String cotacaoId,
    @NotNull(message = "O endereço é obrigatório.")
        @Positive(message = "O ID do endereço deve ser maior que zero.")
        Long enderecoId,
    @NotEmpty(message = "Informe ao menos um item.")
        @Size(max = 30, message = "Informe no máximo 30 itens.")
        List<@NotNull(message = "O item não pode ser nulo.") @Valid ItemInput> itens) {}
