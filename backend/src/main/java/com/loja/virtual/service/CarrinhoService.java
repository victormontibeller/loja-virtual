package com.loja.virtual.service;

import com.loja.virtual.dto.*;
import com.loja.virtual.exception.EntityNotFoundException;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.gateway.*;
import com.loja.virtual.model.*;
import com.loja.virtual.model.enums.Status;
import com.loja.virtual.repository.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CarrinhoService {
  private final SkuRepository skus;

  public static String hash(String s) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  public static List<ItemInput> normalizar(List<ItemInput> itens) {
    var map = new TreeMap<Long, Integer>();
    for (var i : itens) {
      if (i == null || i.skuId() == null || i.quantidade() < 1)
        throw OperacaoException.invalida("Informe itens com SKU e quantidade maior que zero.");
      map.merge(i.skuId(), i.quantidade(), Math::addExact);
    }
    return map.entrySet().stream().map(e -> new ItemInput(e.getKey(), e.getValue())).toList();
  }

  public Resumo carregar(List<ItemInput> itens, boolean bloquear) {
    var linhas = new ArrayList<Linha>();
    BigDecimal total = BigDecimal.ZERO;
    int prazo = 0;
    for (var i : normalizar(itens)) {
      Sku s =
          (bloquear ? skus.bloquear(i.skuId()) : skus.findById(i.skuId()))
              .orElseThrow(EntityNotFoundException::new);
      linhas.add(linha(s, i.quantidade()));
      total = total.add(s.getPreco().multiply(BigDecimal.valueOf(i.quantidade())));
      if (s.getModalidade() == Modalidade.ENCOMENDA) prazo = Math.max(prazo, s.getPrazoProducao());
    }
    if (total.compareTo(new BigDecimal("9999999999.99")) > 0)
      throw OperacaoException.invalida("O total do carrinho ultrapassa o limite permitido.");
    return new Resumo(List.copyOf(linhas), total, prazo, hash(linhas.toString()));
  }

  public Linha linhaPublica(Long skuId, int quantidade) {
    Sku sku = skus.findById(skuId).filter(CarrinhoService::publicado)
        .orElseThrow(EntityNotFoundException::new);
    return linha(sku, quantidade);
  }

  private static Linha linha(Sku s, int quantidade) {
    validar(s, quantidade);
    String descricao = s.getProduto().getNome() + " · " + s.getMaterial() + " · "
        + s.getCor() + " · " + s.getTamanho();
    var volume = new FreteGateway.Volume(s.getPesoGramas(), s.getComprimentoCm(),
        s.getLarguraCm(), s.getAlturaCm(), quantidade);
    return new Linha(s.getId(), descricao, quantidade, s.getPreco(), s.getModalidade(),
        s.getPrazoProducao(), volume);
  }

  private static boolean publicado(Sku s) {
    return s.isAtivo() && s.getProduto().isAtivo()
        && s.getProduto().getFamilia().getStatus() == Status.ATIVO;
  }

  public static void validar(Sku s, int quantidade) {
    if (!publicado(s) || quantidade > s.getLimitePorPedido())
      throw OperacaoException.conflito(
          "ITEM_INDISPONIVEL", "Uma opção do carrinho não está disponível.");
    int livre =
        s.getModalidade() == Modalidade.PRONTA_ENTREGA
            ? s.getEstoque() - s.getReservado()
            : s.getLimitePendentes() - s.getPendentes();
    if (livre < quantidade)
      throw OperacaoException.conflito(
          "SALDO_INSUFICIENTE", "Estoque ou capacidade insuficiente. Atualize o carrinho.");
  }

  public record Linha(
      Long skuId,
      String descricao,
      int quantidade,
      BigDecimal preco,
      Modalidade modalidade,
      int prazoProducao,
      FreteGateway.Volume volume) {}

  public record Resumo(List<Linha> linhas, BigDecimal total, int prazo, String hash) {}
}
