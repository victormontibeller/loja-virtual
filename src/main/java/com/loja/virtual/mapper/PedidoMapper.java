package com.loja.virtual.mapper;

import com.loja.virtual.dto.PedidoDTO;
import com.loja.virtual.model.Pedido;

public final class PedidoMapper {

    private PedidoMapper() {}

    public static PedidoDTO toDTO(Pedido pedido) {
        if (pedido == null) return null;
        return new PedidoDTO(
                pedido.getId(),
                pedido.getCodigo(),
                pedido.getCliente() != null ? pedido.getCliente().getId() : null,
                pedido.getCliente() != null ? pedido.getCliente().getNome() : null,
                pedido.getEnderecoEntrega() != null ? pedido.getEnderecoEntrega().getId() : null,
                pedido.getItens().stream().map(ItemPedidoMapper::toDTO).toList(),
                pedido.getStatusPedido(),
                pedido.getDataPedido(),
                pedido.getValorTotal(),
                pedido.getObservacao());
    }

    public static void updateEntity(Pedido pedido, PedidoDTO dto) {
        if (pedido == null || dto == null) return;

        // Campos de controle (status/data/valorTotal/itens) são geridos pelas regras de negócio no service.
        pedido.setObservacao(dto.observacao());
    }

    public static Pedido toEntity(PedidoDTO dto) {
        if (dto == null) return null;
        Pedido pedido = new Pedido();
        updateEntity(pedido, dto);
        return pedido;
    }
}
