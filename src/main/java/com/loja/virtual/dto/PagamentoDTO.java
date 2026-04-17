package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.loja.virtual.model.enums.FormaPagamento;
import com.loja.virtual.model.enums.StatusPagamento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = false)
public record PagamentoDTO(

        Long id,

        @NotNull(message = "O ID do pedido é obrigatório.")
        @Positive(message = "O ID do pedido deve ser um número positivo.")
        Long pedidoId,

        @NotNull(message = "A forma de pagamento é obrigatória.")
        FormaPagamento formaPagamento,

        StatusPagamento statusPagamento,

        BigDecimal valor,

        LocalDateTime dataPagamento
) {}
