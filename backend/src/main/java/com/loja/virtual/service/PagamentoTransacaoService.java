package com.loja.virtual.service;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.exception.EntityNotFoundException;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.gateway.PagamentoGateway;
import com.loja.virtual.model.*;
import com.loja.virtual.repository.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PagamentoTransacaoService {
  private final TentativaPagamentoRepository tentativas;
  private final PedidoRepository pedidos;
  private final PedidoService fluxo;
  private final LojaProperties config;
  private final AcessoService acesso;

  @Transactional
  public void aplicar(PagamentoGateway.Situacao situacao) {
    var original =
        tentativas
            .findByExternoId(situacao.id())
            .or(() -> tentativas.findByReferencia(situacao.referencia()))
            .orElseThrow(EntityNotFoundException::new);
    var t = tentativas.bloquear(original.getId()).orElseThrow(EntityNotFoundException::new);
    var p =
        pedidos
            .bloquear(t.getPedidoId())
            .orElseThrow(
                () -> new IllegalStateException("Pedido da tentativa de pagamento ausente."));
    if ((t.getExternoId() != null && !t.getExternoId().equals(situacao.id()))
        || !t.getReferencia().equals(situacao.referencia())
        || !config.getMercadoPago().getRecebedorId().equals(situacao.recebedor())
        || !"BRL".equals(situacao.moeda())
        || p.getTotal().compareTo(situacao.total()) != 0
        || config.getMercadoPago().isLiveMode() != situacao.liveMode())
      throw OperacaoException.invalida("O pagamento consultado não corresponde ao pedido.");
    t.setExternoId(situacao.id());
    t.setAtualizadoEm(Instant.now());
    if (p.getPagamento().equals("ESTORNADO")) return;
    if ("refunded".equals(situacao.estado())) {
      if (!p.getEntrega().equals("AGUARDANDO")) {
        p.setPagamento("REVISAO");
        t.setEstado("REVISAO");
        fluxo.registrar(p, "REEMBOLSO_APOS_ENVIO_REVISAR");
        return;
      }
      restaurar(p);
      p.setPagamento("ESTORNADO");
      p.setCancelado(true);
      t.setEstado("ESTORNADO");
      fluxo.registrar(p, "REEMBOLSO_CONFIRMADO");
      return;
    }
    if (List.of("APROVADO", "REVISAO", "REEMBOLSANDO").contains(p.getPagamento())) return;
    if ("processed".equals(situacao.estado()) && p.getTotal().compareTo(situacao.pago()) == 0) {
      var mapa = new HashMap<Long, Sku>();
      fluxo.bloquearSkus(p).forEach(s -> mapa.put(s.getId(), s));
      boolean pode = !p.isCancelado();
      if (!p.isReservaAtiva() && pode) {
        for (var i : p.getItens()) {
          var s = mapa.get(i.getSkuId());
          try {
            CarrinhoService.validar(s, i.getQuantidade());
          } catch (OperacaoException e) {
            pode = false;
            break;
          }
        }
      }
      if (!pode) {
        fluxo.liberar(p);
        p.setPagamento("REVISAO");
        t.setEstado("REVISAO");
        fluxo.registrar(p, "PAGAMENTO_TARDIO_REQUER_REEMBOLSO");
        return;
      }
      for (var i : p.getItens()) {
        var s = mapa.get(i.getSkuId());
        if (i.getModalidade() == Modalidade.PRONTA_ENTREGA) {
          if (p.isReservaAtiva()) s.setReservado(s.getReservado() - i.getQuantidade());
          s.setEstoque(s.getEstoque() - i.getQuantidade());
        } else if (!p.isReservaAtiva()) s.setPendentes(s.getPendentes() + i.getQuantidade());
      }
      p.setReservaAtiva(false);
      p.setEstoqueBaixado(true);
      p.setPagamento("APROVADO");
      if (p.getProducao().equals("AGUARDANDO_PAGAMENTO")) p.setProducao("AGUARDANDO");
      t.setEstado("APROVADO");
      fluxo.registrar(p, "PAGAMENTO_CONFIRMADO");
    } else if (List.of("canceled", "expired", "failed").contains(situacao.estado())) {
      fluxo.liberar(p);
      if (!p.isCancelado()) fluxo.registrar(p, "PAGAMENTO_ENCERRADO");
      p.setCancelado(true);
      t.setEstado("ENCERRADO");
    }
  }

  private void restaurar(Pedido p) {
    fluxo.liberar(p);
    if (!p.isEstoqueBaixado()) return;
    var mapa = new HashMap<Long, Sku>();
    fluxo.bloquearSkus(p).forEach(s -> mapa.put(s.getId(), s));
    for (var i : p.getItens()) {
      var s = mapa.get(i.getSkuId());
      if (i.getModalidade() == Modalidade.PRONTA_ENTREGA)
        s.setEstoque(s.getEstoque() + i.getQuantidade());
      else if (!p.getProducao().equals("CONCLUIDA"))
        s.setPendentes(s.getPendentes() - i.getQuantidade());
    }
    p.setEstoqueBaixado(false);
  }

  @Transactional
  public TentativaPagamento solicitarReembolso(Long pedidoId) {
    acesso.admin();
    var original = tentativas.findByPedidoId(pedidoId).orElseThrow(EntityNotFoundException::new);
    var t = tentativas.bloquear(original.getId()).orElseThrow(EntityNotFoundException::new);
    var p = pedidos.bloquear(pedidoId).orElseThrow(EntityNotFoundException::new);
    if (p.getPagamento().equals("ESTORNADO")) return t;
    if (!p.getEntrega().equals("AGUARDANDO")
        || !List.of("APROVADO", "REVISAO", "REEMBOLSANDO").contains(p.getPagamento()))
      throw OperacaoException.invalida(
          "O reembolso exige pagamento aprovado ou em revisão e pedido ainda não enviado.");
    t.setReembolsoSolicitado(true);
    if (t.getReembolsoChave() == null) t.setReembolsoChave(UUID.randomUUID().toString());
    t.setEstado("REEMBOLSANDO");
    p.setPagamento("REEMBOLSANDO");
    p.setCancelamentoSolicitado(true);
    fluxo.registrar(p, "REEMBOLSO_SOLICITADO");
    return t;
  }
}
