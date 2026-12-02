package com.loja.virtual.service;

import com.loja.virtual.dto.*;
import com.loja.virtual.exception.EntityNotFoundException;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.mapper.LojaMapper;
import com.loja.virtual.model.*;
import com.loja.virtual.repository.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PedidoService {
  private final PedidoRepository pedidos;
  private final TentativaPagamentoRepository tentativas;
  private final HistoricoPedidoRepository historico;
  private final SkuRepository skus;
  private final AcessoService acesso;

  public ResumoPedidosView resumo() {
    acesso.admin();
    return pedidos.resumo();
  }

  public Pagina<PedidoView> fila(FilaPedido fila, Pageable page) {
    acesso.admin();
    var ordem = Sort.by("criadoEm", "id");
    var pag = PageRequest.of(page.getPageNumber(), Math.min(page.getPageSize(), 100), ordem);
    return pagina(switch (fila) {
      case PRODUCAO -> pedidos.filaProducao(pag);
      case EXPEDICAO -> pedidos.filaExpedicao(pag);
      case ANALISE -> pedidos.filaAnalise(pag);
    });
  }

  public PedidoView obter(Long id, boolean admin) {
    if (admin) acesso.admin();
    var p = pedidos.findById(id).orElseThrow(EntityNotFoundException::new);
    if (!admin && !p.getClienteId().equals(acesso.clienteId())) throw new EntityNotFoundException();
    return view(p);
  }

  public Pagina<PedidoView> listar(Pageable page, boolean admin) {
    if (admin) acesso.admin();
    var pag =
        PageRequest.of(
            page.getPageNumber(),
            Math.min(page.getPageSize(), 100),
            Sort.by(Sort.Direction.DESC, "id"));
    return pagina(admin ? pedidos.findAll(pag) : pedidos.findByClienteId(acesso.clienteId(), pag));
  }

  private Pagina<PedidoView> pagina(Page<Pedido> pagina) {
    if (pagina.isEmpty()) return Pagina.of(pagina.map(this::view));
    var ids = pagina.getContent().stream().map(Pedido::getId).toList();
    pedidos.carregarItens(ids);
    var urls = new HashMap<Long, String>();
    tentativas.findByPedidoIdIn(ids).forEach(t -> urls.put(t.getPedidoId(), t.getCheckoutUrl()));
    var historias = new HashMap<Long, List<HistoricoPedido>>();
    historico
        .findByPedidoIdInOrderById(ids)
        .forEach(h -> historias.computeIfAbsent(h.getPedidoId(), id -> new ArrayList<>()).add(h));
    return Pagina.of(
        pagina.map(
            p ->
                LojaMapper.pedido(
                    p,
                    podePagar(p) ? urls.get(p.getId()) : null,
                    historias.getOrDefault(p.getId(), List.of()))));
  }

  private static boolean podePagar(Pedido p) {
    return !p.isCancelado() && p.isReservaAtiva() && p.getPagamento().equals("PENDENTE");
  }

  public PedidoView view(Pedido p) {
    String url =
        podePagar(p)
            ? tentativas
                .findByPedidoId(p.getId())
                .map(TentativaPagamento::getCheckoutUrl)
                .orElse(null)
            : null;
    return LojaMapper.pedido(p, url, historico.findByPedidoIdOrderById(p.getId()));
  }

  public void registrar(Pedido p, String acao) {
    var h = new HistoricoPedido();
    h.setPedidoId(p.getId());
    h.setAcao(acao);
    var auth =
        org.springframework.security.core.context.SecurityContextHolder.getContext()
            .getAuthentication();
    if (auth != null && auth.getPrincipal() instanceof Usuario u) h.setUsuarioId(u.getId());
    h.setCriadoEm(Instant.now());
    historico.save(h);
  }

  public List<Sku> bloquearSkus(Pedido p) {
    return p.getItens().stream()
        .map(ItemPedido::getSkuId)
        .distinct()
        .sorted()
        .map(
            id ->
                skus.bloquear(id)
                    .orElseThrow(
                        () -> new IllegalStateException("SKU persistido do pedido ausente.")))
        .toList();
  }

  public void liberar(Pedido p) {
    if (!p.isReservaAtiva()) return;
    var mapa = new HashMap<Long, Sku>();
    bloquearSkus(p).forEach(s -> mapa.put(s.getId(), s));
    for (var i : p.getItens()) {
      var s = mapa.get(i.getSkuId());
      if (i.getModalidade() == Modalidade.PRONTA_ENTREGA)
        s.setReservado(s.getReservado() - i.getQuantidade());
      else s.setPendentes(s.getPendentes() - i.getQuantidade());
    }
    p.setReservaAtiva(false);
  }

  @Transactional
  public void expirar(Long id) {
    var p = pedidos.bloquear(id).orElseThrow(EntityNotFoundException::new);
    if (p.getPagamento().equals("PENDENTE")
        && p.getExpiraEm().isBefore(Instant.now())
        && p.isReservaAtiva()) {
      liberar(p);
      registrar(p, "RESERVA_EXPIRADA");
    }
  }

  @Transactional
  public PedidoView cancelar(Long id) {
    var p = pedidos.bloquear(id).orElseThrow(EntityNotFoundException::new);
    if (!p.getClienteId().equals(acesso.clienteId())) throw new EntityNotFoundException();
    if (!p.getEntrega().equals("AGUARDANDO"))
      throw OperacaoException.invalida("O pedido não pode ser cancelado após o envio.");
    if (p.isCancelado()) return view(p);
    if (p.getPagamento().equals("PENDENTE")) {
      liberar(p);
      p.setCancelado(true);
      registrar(p, "CANCELADO_PELO_COMPRADOR");
    } else if (p.getPagamento().equals("APROVADO") || p.getPagamento().equals("REVISAO")) {
      p.setCancelamentoSolicitado(true);
      registrar(p, "CANCELAMENTO_SOLICITADO");
    } else throw OperacaoException.invalida("O estado do pagamento não permite cancelar o pedido.");
    return view(p);
  }

  @Transactional
  public PedidoView produzir(Long id, boolean concluir) {
    acesso.admin();
    var p = pedidos.bloquear(id).orElseThrow(EntityNotFoundException::new);
    if (!p.getPagamento().equals("APROVADO")
        || p.isCancelado()
        || p.isCancelamentoSolicitado()
        || !p.getEntrega().equals("AGUARDANDO"))
      throw OperacaoException.invalida(
          "A produção exige pagamento aprovado e pedido aguardando envio, sem cancelamento.");
    String esperado = concluir ? "EM_PRODUCAO" : "AGUARDANDO";
    if (!p.getProducao().equals(esperado))
      throw OperacaoException.invalida("O estado da produção não permite esta alteração.");
    if (concluir) {
      var mapa = new HashMap<Long, Sku>();
      bloquearSkus(p).forEach(s -> mapa.put(s.getId(), s));
      for (var i : p.getItens())
        if (i.getModalidade() == Modalidade.ENCOMENDA) {
          var s = mapa.get(i.getSkuId());
          s.setPendentes(s.getPendentes() - i.getQuantidade());
        }
    }
    p.setProducao(concluir ? "CONCLUIDA" : "EM_PRODUCAO");
    registrar(p, p.getProducao());
    return view(p);
  }

  @Transactional
  public PedidoView expedir(Long id, ExpedicaoInput d) {
    acesso.admin();
    var p = pedidos.bloquear(id).orElseThrow(EntityNotFoundException::new);
    if (!p.getPagamento().equals("APROVADO")
        || p.isCancelado()
        || p.isCancelamentoSolicitado()
        || !List.of("NAO_NECESSARIA", "CONCLUIDA").contains(p.getProducao())
        || !p.getEntrega().equals("AGUARDANDO"))
      throw OperacaoException.invalida(
          "A expedição exige pagamento aprovado, produção concluída ou dispensada e pedido"
              + " aguardando envio, sem cancelamento.");
    p.setRastreamento(d.rastreamento());
    p.setEntrega("ENVIADO");
    registrar(p, "ENVIADO");
    return view(p);
  }

  @Transactional
  public PedidoView entregar(Long id) {
    acesso.admin();
    var p = pedidos.bloquear(id).orElseThrow(EntityNotFoundException::new);
    if (!p.getEntrega().equals("ENVIADO"))
      throw OperacaoException.invalida("A entrega só pode ser confirmada após o envio.");
    p.setEntrega("ENTREGUE");
    registrar(p, "ENTREGUE");
    return view(p);
  }
}
