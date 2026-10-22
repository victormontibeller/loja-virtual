package com.loja.virtual.service;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.dto.*;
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
public class CheckoutTransacaoService {
  private final AcessoService acesso;
  private final ClienteRepository clientes;
  private final ContaService conta;
  private final CarrinhoService carrinho;
  private final CotacaoFreteRepository cotacoes;
  private final SkuRepository skus;
  private final PedidoRepository pedidos;
  private final TentativaPagamentoRepository tentativas;
  private final PedidoService pedidoService;
  private final CalendarioService calendario;
  private final LojaProperties config;

  public String hash(CheckoutInput d) {
    return CarrinhoService.hash(
        d.cotacaoId() + "|" + d.enderecoId() + "|" + CarrinhoService.normalizar(d.itens()));
  }

  public Optional<TentativaPagamento> existente(String chave, CheckoutInput d) {
    var t = tentativas.findByClienteIdAndChave(acesso.clienteId(), chave);
    t.ifPresent(
        v -> {
          if (!v.getHashRequisicao().equals(hash(d)))
            throw OperacaoException.conflito(
                "CHAVE_REUTILIZADA", "Esta chave já foi usada com outro conteúdo.");
        });
    return t;
  }

  @Transactional
  public Long reservar(String chave, CheckoutInput d, CotacaoService.Contexto contexto) {
    var cliente = clientes.bloquear(acesso.clienteId()).orElseThrow(EntityNotFoundException::new);
    var anterior = existente(chave, d);
    if (anterior.isPresent()) return anterior.get().getId();
    if (cliente.getCpfCnpj() == null
        || cliente.getTelefone() == null
        || cliente.getTelefone().isBlank())
      throw OperacaoException.conflito(
          "PERFIL_INCOMPLETO", "Informe CPF e telefone no perfil antes de comprar.");
    var endereco = conta.endereco(d.enderecoId());
    var resumo = carrinho.carregar(d.itens(), true);
    var q =
        cotacoes
            .findByReferenciaAndClienteId(d.cotacaoId(), cliente.getId())
            .orElseThrow(EntityNotFoundException::new);
    CotacaoService.validar(q, contexto);
    if (!resumo.hash().equals(contexto.carrinho().hash()))
      throw OperacaoException.conflito(
          "CARRINHO_ALTERADO", "O carrinho mudou. Calcule o frete novamente.");
    var atual = com.loja.virtual.mapper.LojaMapper.endereco(endereco);
    if (!CarrinhoService.hash(
            new tools.jackson.databind.json.JsonMapper().writeValueAsString(atual))
        .equals(q.getHashEndereco()))
      throw OperacaoException.conflito("ENDERECO_ALTERADO", "O endereço mudou. Calcule novamente.");
    var p = new Pedido();
    p.setCodigo("PED-" + UUID.randomUUID().toString().toUpperCase());
    p.setClienteId(cliente.getId());
    p.setEmail(cliente.getEmail());
    p.setEnderecoSnapshot(contexto.endereco());
    p.setSubtotal(resumo.total());
    p.setFrete(q.getValor());
    p.setTotal(resumo.total().add(q.getValor()));
    p.setServicoFrete(q.getServico());
    p.setPrazoPreparacao(resumo.prazo());
    p.setPrazoTransito(q.getPrazoDias());
    p.setEntregaEstimada(calendario.entrega(resumo.prazo(), q.getPrazoDias()));
    p.setCriadoEm(Instant.now());
    p.setExpiraEm(p.getCriadoEm().plusSeconds(config.getReservaMinutos() * 60L));
    for (var l : resumo.linhas()) {
      var s =
          skus.findById(l.skuId())
              .orElseThrow(() -> new IllegalStateException("SKU reservado ausente após bloqueio."));
      if (l.modalidade() == Modalidade.PRONTA_ENTREGA)
        s.setReservado(s.getReservado() + l.quantidade());
      else {
        s.setPendentes(s.getPendentes() + l.quantidade());
        p.setProducao("AGUARDANDO_PAGAMENTO");
      }
      var i = new ItemPedido();
      i.setPedido(p);
      i.setSkuId(l.skuId());
      i.setDescricao(l.descricao());
      i.setModalidade(l.modalidade());
      i.setQuantidade(l.quantidade());
      i.setPrecoUnitario(l.preco());
      p.getItens().add(i);
    }
    pedidos.save(p);
    q.setUtilizada(true);
    var t = new TentativaPagamento();
    t.setPedidoId(p.getId());
    t.setClienteId(cliente.getId());
    t.setChave(chave);
    t.setHashRequisicao(hash(d));
    t.setReferencia(UUID.randomUUID().toString());
    t.setAtualizadoEm(Instant.now());
    tentativas.save(t);
    pedidoService.registrar(p, "PEDIDO_CRIADO");
    return t.getId();
  }

  public record Envio(Long tentativaId, PagamentoGateway.Comando comando) {}

  @Transactional
  public Optional<Envio> iniciar(Long id) {
    var t = tentativas.bloquear(id).orElseThrow(EntityNotFoundException::new);
    var p =
        pedidos
            .bloquear(t.getPedidoId())
            .orElseThrow(
                () -> new IllegalStateException("Pedido da tentativa de pagamento ausente."));
    if (t.getExternoId() != null) return Optional.empty();
    if (p.isCancelado() || !p.isReservaAtiva() || p.getExpiraEm().isBefore(Instant.now())) {
      t.setEstado("ENCERRADO");
      t.setAtualizadoEm(Instant.now());
      return Optional.empty();
    }
    if (t.getLeaseAte() != null && t.getLeaseAte().isAfter(Instant.now())) return Optional.empty();
    t.setLeaseAte(Instant.now().plusSeconds(60));
    t.setAtualizadoEm(Instant.now());
    var itens = new ArrayList<PagamentoGateway.Linha>();
    p.getItens()
        .forEach(
            i ->
                itens.add(
                    new PagamentoGateway.Linha(
                        i.getDescricao(), i.getQuantidade(), i.getPrecoUnitario())));
    if (p.getFrete().signum() > 0)
      itens.add(
          new PagamentoGateway.Linha("Frete Correios " + p.getServicoFrete(), 1, p.getFrete()));
    return Optional.of(
        new Envio(
            id,
            new PagamentoGateway.Comando(
                t.getReferencia(), p.getEmail(), p.getTotal(), itens, p.getExpiraEm(), p.getId())));
  }

  @Transactional
  public void criado(Long id, PagamentoGateway.Criado resposta) {
    var t = tentativas.bloquear(id).orElseThrow(EntityNotFoundException::new);
    if (t.getExternoId() != null && !t.getExternoId().equals(resposta.id()))
      throw OperacaoException.invalida(
          "O pagamento retornado não corresponde à tentativa existente.");
    t.setExternoId(resposta.id());
    t.setCheckoutUrl(resposta.checkoutUrl());
    if (List.of("CRIANDO", "ENCERRADO").contains(t.getEstado())) t.setEstado("PENDENTE");
    t.setLeaseAte(null);
    t.setAtualizadoEm(Instant.now());
  }

  @Transactional
  public void falhou(Long id) {
    var t = tentativas.bloquear(id).orElseThrow(EntityNotFoundException::new);
    t.setLeaseAte(null);
    t.setAtualizadoEm(Instant.now());
  }

  public Long pedidoId(Long id) {
    return tentativas.findById(id).orElseThrow(EntityNotFoundException::new).getPedidoId();
  }
}
