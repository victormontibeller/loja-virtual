package com.loja.virtual.mapper;

import com.loja.virtual.dto.ItemPedidoDTO;
import com.loja.virtual.model.ItemPedido;
import com.loja.virtual.model.Pedido;
import com.loja.virtual.model.Produto;

public final class ItemPedidoMapper {

    private ItemPedidoMapper() {}

    public static ItemPedidoDTO toDTO(ItemPedido item) {
        if (item == null) return null;
        return new ItemPedidoDTO(
                item.getId(),
                item.getProduto() != null ? item.getProduto().getId() : null,
                item.getProduto() != null ? item.getProduto().getDescricao() : null,
                item.getQuantidade(),
                item.getPrecoUnitario(),
                item.getSubtotal());
    }

    public static ItemPedido toEntity(ItemPedidoDTO dto, Pedido pedido, Produto produto) {
        if (dto == null) return null;
        ItemPedido item = new ItemPedido();
        item.setPedido(pedido);
        item.setProduto(produto);
        item.setQuantidade(dto.quantidade());
        item.setPrecoUnitario(produto.getPreco());
        item.calcularSubtotal();
        return item;
    }
}
