package com.loja.virtual.service;

import com.loja.virtual.dto.*;
import com.loja.virtual.exception.EntityNotFoundException;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.gateway.*;
import com.loja.virtual.mapper.LojaMapper;
import com.loja.virtual.model.*;
import com.loja.virtual.repository.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class CotacaoService {
  private final ContaService conta;
  private final CarrinhoService carrinho;
  private final FreteGateway frete;
  private final LimiteEstimativaFrete limiteEstimativa;
  private final CalendarioService calendario;
  private final CotacaoFreteRepository cotacoes;
  private final TransactionTemplate tx;
  private final JsonMapper json;

  public record Contexto(
      Long clienteId,
      Long enderecoId,
      String endereco,
      String cep,
      CarrinhoService.Resumo carrinho) {}

  public Contexto contexto(CotacaoInput d) {
    return tx.execute(
        s -> {
          var e = conta.endereco(d.enderecoId());
          return new Contexto(
              e.getCliente().getId(),
              e.getId(),
              json.writeValueAsString(LojaMapper.endereco(e)),
              e.getCep(),
              carrinho.carregar(d.itens(), false));
        });
  }

  public List<CotacaoView> cotar(CotacaoInput d) {
    var c = contexto(d);
    var ofertas = consultar(c);
    return tx.execute(
        s ->
            ofertas.stream()
                .map(
                    o -> {
                      var q = new CotacaoFrete();
                      q.setReferencia(UUID.randomUUID().toString());
                      q.setClienteId(c.clienteId());
                      q.setEnderecoId(c.enderecoId());
                      q.setHashEndereco(CarrinhoService.hash(c.endereco()));
                      q.setHashCarrinho(c.carrinho().hash());
                      q.setServico(o.servico());
                      q.setValor(o.valor());
                      q.setPrazoDias(o.prazoDias());
                      q.setExpiraEm(Instant.now().plusSeconds(900));
                      cotacoes.save(q);
                      return new CotacaoView(
                          q.getReferencia(),
                          q.getServico(),
                          c.carrinho().total(),
                          c.carrinho().total().add(q.getValor()),
                          q.getValor(),
                          q.getPrazoDias(),
                          c.carrinho().prazo(),
                          o.entregaEstimada(),
                          q.getExpiraEm());
                    })
                .toList());
  }

  public List<EstimativaFreteView> estimar(EstimativaFreteInput d, String ip) {
    limiteEstimativa.registrar(ip);
    var linha = carrinho.linhaPublica(d.skuId(), d.quantidade());
    int preparo = linha.modalidade() == Modalidade.ENCOMENDA ? linha.prazoProducao() : 0;
    return consultar(d.cep(), List.of(linha.volume()), preparo);
  }

  private List<EstimativaFreteView> consultar(Contexto c) {
    var volumes = c.carrinho().linhas().stream().map(CarrinhoService.Linha::volume).toList();
    return consultar(c.cep(), volumes, c.carrinho().prazo());
  }

  private List<EstimativaFreteView> consultar(
      String cep, List<FreteGateway.Volume> volumes, int preparo) {
    var postagem = calendario.somarUteis(calendario.hoje(), preparo);
    return frete.cotar(cep, volumes, postagem).stream()
        .map(opcao -> new EstimativaFreteView(opcao.servico(), opcao.valor(), opcao.prazoDias(),
            preparo, postagem.plusDays(opcao.prazoDias())))
        .toList();
  }

  public Contexto revalidar(CheckoutInput d) {
    var c = contexto(new CotacaoInput(d.enderecoId(), d.itens()));
    var q =
        cotacoes
            .findByReferenciaAndClienteId(d.cotacaoId(), c.clienteId())
            .orElseThrow(EntityNotFoundException::new);
    validar(q, c);
    if (consultar(c).stream()
        .noneMatch(
            o ->
                o.servico().equals(q.getServico())
                    && o.valor().compareTo(q.getValor()) == 0
                    && o.prazoDias() == q.getPrazoDias()))
      throw OperacaoException.conflito("FRETE_ALTERADO", "O frete mudou. Solicite nova cotação.");
    return c;
  }

  public static void validar(CotacaoFrete q, Contexto c) {
    if (q.isUtilizada()
        || q.getExpiraEm().isBefore(Instant.now())
        || !q.getEnderecoId().equals(c.enderecoId())
        || !q.getHashEndereco().equals(CarrinhoService.hash(c.endereco()))
        || !q.getHashCarrinho().equals(c.carrinho().hash()))
      throw OperacaoException.conflito(
          "COTACAO_INVALIDA", "Cotação expirada ou carrinho/endereço alterado. Calcule novamente.");
  }
}
