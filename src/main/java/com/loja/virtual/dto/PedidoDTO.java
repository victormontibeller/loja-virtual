package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.loja.virtual.model.enums.StatusPedido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = false)
public record PedidoDTO(

        Long id,

        String codigo,

        @NotNull(message = "O ID do cliente é obrigatório.")
        @Positive(message = "O ID do cliente deve ser um número positivo.")
        Long clienteId,

        String nomeCliente,

        @NotNull(message = "O ID do endereço de entrega é obrigatório.")
        @Positive(message = "O ID do endereço deve ser um número positivo.")
        Long enderecoEntregaId,

        @NotEmpty(message = "O pedido deve conter pelo menos um item.")
        @Valid
        List<ItemPedidoDTO> itens,

        StatusPedido statusPedido,

        LocalDateTime dataPedido,

        BigDecimal valorTotal,

        @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres.")
        String observacao
) {}
