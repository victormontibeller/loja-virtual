package com.loja.virtual.mapper;

import com.loja.virtual.dto.PagamentoDTO;
import com.loja.virtual.model.Pagamento;
import com.loja.virtual.model.Pedido;

public final class PagamentoMapper {

    private PagamentoMapper() {}

    public static PagamentoDTO toDTO(Pagamento pagamento) {
        if (pagamento == null) return null;
        return new PagamentoDTO(
                pagamento.getId(),
                pagamento.getPedido() != null ? pagamento.getPedido().getId() : null,
                pagamento.getFormaPagamento(),
                pagamento.getStatusPagamento(),
                pagamento.getValor(),
                pagamento.getDataPagamento());
    }

    public static Pagamento toEntity(PagamentoDTO dto, Pedido pedido) {
        if (dto == null) return null;
        Pagamento pagamento = new Pagamento();
        pagamento.setPedido(pedido);
        pagamento.setFormaPagamento(dto.formaPagamento());
        pagamento.setValor(pedido.getValorTotal());
        return pagamento;
    }
}
