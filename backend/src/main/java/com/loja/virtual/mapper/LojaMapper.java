package com.loja.virtual.mapper;

import com.loja.virtual.dto.*;
import com.loja.virtual.model.*;
import com.loja.virtual.model.enums.Status;
import java.math.BigDecimal;
import java.util.*;

public final class LojaMapper {
  private LojaMapper() {}

  public static PerfilView perfil(Cliente c) {
    return new PerfilView(c.getId(), c.getNome(), c.getEmail(), c.getCpfCnpj(), c.getTelefone());
  }

  public static EnderecoView endereco(Endereco e) {
    return new EnderecoView(
        e.getId(),
        e.getLogradouro(),
        e.getNumero(),
        e.getComplemento(),
        e.getBairro(),
        e.getCidade(),
        e.getEstado(),
        e.getCep());
  }

  public static void endereco(Endereco e, EnderecoInput d) {
    e.setLogradouro(d.logradouro());
    e.setNumero(d.numero());
    e.setComplemento(d.complemento());
    e.setBairro(d.bairro());
    e.setCidade(d.cidade());
    e.setEstado(d.estado());
    e.setCep(d.cep());
  }

  public static FamiliaView familia(Familia f) {
    return new FamiliaView(
        f.getId(), f.getCodigo(), f.getDescricao(), f.getStatus() == Status.ATIVO);
  }

  public static SkuView sku(Sku s) {
    int disponivel =
        s.getModalidade() == Modalidade.PRONTA_ENTREGA
            ? s.getEstoque() - s.getReservado()
            : s.getLimitePendentes() - s.getPendentes();
    return new SkuView(
        s.getId(),
        s.getVersao(),
        s.getCodigo(),
        s.getMaterial(),
        s.getCor(),
        s.getTamanho(),
        s.getPreco(),
        s.getModalidade(),
        s.isAtivo(),
        Math.max(0, disponivel),
        s.getEstoque(),
        s.getReservado(),
        s.getPendentes(),
        s.getLimitePendentes(),
        s.getLimitePorPedido(),
        s.getPrazoProducao(),
        s.getPesoGramas(),
        s.getComprimentoCm(),
        s.getLarguraCm(),
        s.getAlturaCm(),
        List.copyOf(s.getImagens()),
        s.getComprimentoPecaCm(),
        s.getLarguraPecaCm(),
        s.getAlturaPecaCm());
  }

  public static ProdutoView produto(Produto p, boolean admin) {
    return new ProdutoView(
        p.getId(),
        p.getVersao(),
        p.getCodigo(),
        p.getSlug(),
        p.getNome(),
        p.getDescricao(),
        p.getCuidados(),
        p.getAcabamento(),
        p.getFamilia().getId(),
        p.getFamilia().getDescricao(),
        p.isAtivo(),
        List.copyOf(p.getImagens()),
        p.getSkus().stream().filter(s -> admin || s.isAtivo()).map(LojaMapper::sku).toList());
  }

  public static PedidoView pedido(Pedido p, String url, List<HistoricoPedido> hist) {
    return new PedidoView(
        p.getId(),
        p.getCodigo(),
        p.getClienteId(),
        p.getEnderecoSnapshot(),
        p.getSubtotal(),
        p.getFrete(),
        p.getTotal(),
        p.getServicoFrete(),
        p.getPrazoPreparacao(),
        p.getPrazoTransito(),
        p.getEntregaEstimada(),
        p.getCriadoEm(),
        p.getExpiraEm(),
        p.isReservaAtiva(),
        p.getPagamento(),
        p.getProducao(),
        p.getEntrega(),
        p.isCancelado(),
        p.isCancelamentoSolicitado(),
        p.getRastreamento(),
        url,
        p.getItens().stream()
            .map(
                i ->
                    new ItemView(
                        i.getSkuId(),
                        i.getDescricao(),
                        i.getModalidade(),
                        i.getQuantidade(),
                        i.getPrecoUnitario(),
                        i.getPrecoUnitario().multiply(BigDecimal.valueOf(i.getQuantidade()))))
            .toList(),
        hist.stream().map(h -> new HistoricoView(h.getAcao(), h.getCriadoEm())).toList());
  }
}
