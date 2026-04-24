package com.loja.virtual.service;

import com.loja.virtual.dto.ItemPedidoDTO;
import com.loja.virtual.dto.PedidoDTO;
import com.loja.virtual.mapper.ItemPedidoMapper;
import com.loja.virtual.mapper.PedidoMapper;
import com.loja.virtual.model.*;
import com.loja.virtual.model.enums.StatusPedido;
import com.loja.virtual.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ClienteRepository clienteRepository;
    private final EnderecoRepository enderecoRepository;
    private final ProdutoRepository produtoRepository;

    public Page<PedidoDTO> buscarTodos(Pageable pageable) {
        Page<Pedido> page = pedidoRepository.findAll(pageable);
        if (page.isEmpty()) {
            throw new EntityNotFoundException("Nenhum pedido encontrado.");
        }
        return page.map(PedidoMapper::toDTO);
    }

    public PedidoDTO buscarPorId(long id) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pedido não encontrado com o ID: " + id));
        return PedidoMapper.toDTO(pedido);
    }

    public List<PedidoDTO> buscarPorClienteId(long clienteId) {
        if (!clienteRepository.existsById(clienteId)) {
            throw new EntityNotFoundException("Cliente não encontrado com o ID: " + clienteId);
        }
        List<Pedido> pedidos = pedidoRepository.findByClienteId(clienteId);
        if (pedidos.isEmpty()) {
            throw new EntityNotFoundException("Nenhum pedido encontrado para o cliente com ID: " + clienteId);
        }
        return pedidos.stream().map(PedidoMapper::toDTO).toList();
    }

    @Transactional
    public PedidoDTO criarPedido(PedidoDTO pedidoDTO) {
        Cliente cliente = clienteRepository.findById(pedidoDTO.clienteId())
                .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado com o ID: " + pedidoDTO.clienteId()));

        Endereco enderecoEntrega = enderecoRepository.findById(pedidoDTO.enderecoEntregaId())
                .orElseThrow(() -> new EntityNotFoundException("Endereço não encontrado com o ID: " + pedidoDTO.enderecoEntregaId()));

        Pedido pedido = PedidoMapper.toEntity(pedidoDTO);
        pedido.setCodigo(gerarCodigoPedido());
        pedido.setCliente(cliente);
        pedido.setEnderecoEntrega(enderecoEntrega);
        pedido.setObservacao(pedidoDTO.observacao());
        pedido.setStatusPedido(StatusPedido.PENDENTE);

        for (ItemPedidoDTO itemDTO : pedidoDTO.itens()) {
            Produto produto = produtoRepository.findById(itemDTO.produtoId())
                    .orElseThrow(() -> new EntityNotFoundException("Produto não encontrado com o ID: " + itemDTO.produtoId()));

            ItemPedido item = ItemPedidoMapper.toEntity(itemDTO, pedido, produto);
            pedido.getItens().add(item);
        }

        pedido.calcularValorTotal();
        pedidoRepository.save(pedido);
        return PedidoMapper.toDTO(pedido);
    }

    @Transactional
    public PedidoDTO atualizarStatus(long id, StatusPedido novoStatus) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pedido não encontrado com o ID: " + id));

        validarTransicaoStatus(pedido.getStatusPedido(), novoStatus);
        pedido.setStatusPedido(novoStatus);
        pedidoRepository.save(pedido);
        return PedidoMapper.toDTO(pedido);
    }

    @Transactional
    public PedidoDTO cancelarPedido(long id) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pedido não encontrado com o ID: " + id));

        if (pedido.getStatusPedido() == StatusPedido.ENTREGUE) {
            throw new IllegalArgumentException("Não é possível cancelar um pedido já entregue.");
        }
        if (pedido.getStatusPedido() == StatusPedido.CANCELADO) {
            throw new IllegalArgumentException("O pedido já está cancelado.");
        }

        pedido.setStatusPedido(StatusPedido.CANCELADO);
        pedidoRepository.save(pedido);
        return PedidoMapper.toDTO(pedido);
    }

    private void validarTransicaoStatus(StatusPedido atual, StatusPedido novo) {
        if (atual == StatusPedido.CANCELADO) {
            throw new IllegalArgumentException("Não é possível alterar o status de um pedido cancelado.");
        }
        if (atual == StatusPedido.ENTREGUE && novo != StatusPedido.ENTREGUE) {
            throw new IllegalArgumentException("Não é possível alterar o status de um pedido já entregue.");
        }
        if (atual == StatusPedido.PENDENTE && novo != StatusPedido.CONFIRMADO && novo != StatusPedido.CANCELADO) {
            throw new IllegalArgumentException("Pedido pendente só pode ser confirmado ou cancelado.");
        }
        if (atual == StatusPedido.CONFIRMADO && novo != StatusPedido.ENVIADO && novo != StatusPedido.CANCELADO) {
            throw new IllegalArgumentException("Pedido confirmado só pode ser enviado ou cancelado.");
        }
        if (atual == StatusPedido.ENVIADO && novo != StatusPedido.ENTREGUE) {
            throw new IllegalArgumentException("Pedido enviado só pode ser marcado como entregue.");
        }
    }

    private String gerarCodigoPedido() {
        return "PED-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
