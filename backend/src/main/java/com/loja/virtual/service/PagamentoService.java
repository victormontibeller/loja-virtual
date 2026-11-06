package com.loja.virtual.service;

import com.loja.virtual.dto.PedidoView;
import com.loja.virtual.gateway.PagamentoGateway;
import com.loja.virtual.model.TentativaPagamento;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PagamentoService {
  private final PagamentoGateway gateway;
  private final PagamentoTransacaoService transacoes;
  private final PedidoService pedidos;

  public void conciliar(String id) {
    transacoes.aplicar(gateway.consultar(id));
  }

  public void reembolsar(TentativaPagamento t) {
    if (t.getEstado().equals("ESTORNADO")) return;
    gateway.reembolsar(t.getExternoId(), t.getReembolsoChave());
    conciliar(t.getExternoId());
  }

  public PedidoView reembolsar(Long id) {
    reembolsar(transacoes.solicitarReembolso(id));
    return pedidos.obter(id, true);
  }
}
