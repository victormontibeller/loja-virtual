package com.loja.virtual.service;

import com.loja.virtual.dto.PagamentoDTO;
import com.loja.virtual.mapper.PagamentoMapper;
import com.loja.virtual.model.Pagamento;
import com.loja.virtual.model.Pedido;
import com.loja.virtual.model.enums.StatusPagamento;
import com.loja.virtual.model.enums.StatusPedido;
import com.loja.virtual.repository.PagamentoRepository;
import com.loja.virtual.repository.PedidoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PagamentoService {

    private final PagamentoRepository pagamentoRepository;
    private final PedidoRepository pedidoRepository;

    public PagamentoDTO buscarPorPedidoId(long pedidoId) {
        Pagamento pagamento = pagamentoRepository.findByPedidoId(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pagamento não encontrado para o pedido com ID: " + pedidoId));
        return PagamentoMapper.toDTO(pagamento);
    }

    @Transactional
    public PagamentoDTO registrarPagamento(PagamentoDTO pagamentoDTO) {
        Pedido pedido = pedidoRepository.findById(pagamentoDTO.pedidoId())
                .orElseThrow(() -> new EntityNotFoundException("Pedido não encontrado com o ID: " + pagamentoDTO.pedidoId()));

        if (pedido.getPagamento() != null) {
            throw new IllegalArgumentException("O pedido já possui um pagamento registrado.");
        }

        if (pedido.getStatusPedido() == StatusPedido.CANCELADO) {
            throw new IllegalArgumentException("Não é possível registrar pagamento para um pedido cancelado.");
        }

        Pagamento pagamento = PagamentoMapper.toEntity(pagamentoDTO, pedido);
        pagamento.setStatusPagamento(StatusPagamento.APROVADO);
        pagamentoRepository.save(pagamento);

        pedido.setPagamento(pagamento);
        pedido.setStatusPedido(StatusPedido.CONFIRMADO);
        pedidoRepository.save(pedido);

        return PagamentoMapper.toDTO(pagamento);
    }

    @Transactional
    public PagamentoDTO estornarPagamento(long pedidoId) {
        Pagamento pagamento = pagamentoRepository.findByPedidoId(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pagamento não encontrado para o pedido com ID: " + pedidoId));

        if (pagamento.getStatusPagamento() == StatusPagamento.ESTORNADO) {
            throw new IllegalArgumentException("O pagamento já foi estornado.");
        }

        pagamento.setStatusPagamento(StatusPagamento.ESTORNADO);
        pagamentoRepository.save(pagamento);

        Pedido pedido = pagamento.getPedido();
        pedido.setStatusPedido(StatusPedido.CANCELADO);
        pedidoRepository.save(pedido);

        return PagamentoMapper.toDTO(pagamento);
    }
}
