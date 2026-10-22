package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;

import com.loja.virtual.dto.*;
import com.loja.virtual.model.*;
import com.loja.virtual.service.CatalogoService;
import jakarta.persistence.EntityManagerFactory;
import java.util.*;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

/** Probes temporárias: demonstram o comportamento observado; não são aceite de segurança. */
class AuditoriaIntegridadeTest extends LojaFluxosTest {
  @Autowired CatalogoService catalogo;
  @Autowired EntityManagerFactory emf;

  @Test void probeEdicaoAntigaRestauraEstoqueVendido() {
    auth(admin);
    var antiga = catalogo.produtoAdmin(pronta.getProduto().getId());
    auth(a);
    var pedido = comprar(pronta);
    pagar(pedido);
    assertThat(skus.findById(pronta.getId()).orElseThrow().getEstoque()).isZero();
    auth(admin);
    catalogo.salvar(antiga.id(), new ProdutoInput(antiga.codigo(), antiga.slug(),
        antiga.nome() + " corrigido", antiga.descricao(), antiga.cuidados(), antiga.acabamento(),
        antiga.familiaId(), antiga.ativo(), antiga.imagens(), antiga.skus().stream().map(s ->
        new SkuInput(s.id(), s.codigo(), s.material(), s.cor(), s.tamanho(), s.preco(),
        s.modalidade(), s.ativo(), s.estoque(), s.limitePendentes(), s.limitePorPedido(),
        s.prazoProducao(), s.pesoGramas(), s.comprimentoCm(), s.larguraCm(), s.alturaCm())).toList()));
    int saldo = skus.findById(pronta.getId()).orElseThrow().getEstoque();
    assertThat(saldo).isEqualTo(1);
    System.out.println("AUDIT estoque: capturado=1, apos_venda=0, apos_editar_nome=" + saldo);
  }

  @Test void probeConsultasCatalogoCrescemPorProduto() {
    String nome = "audit-" + UUID.randomUUID();
    tx.executeWithoutResult(t -> {
      var f = familias.findById(pronta.getProduto().getFamilia().getId()).orElseThrow();
      for (int i=0; i<21; i++) {
        var p = new Produto(); p.setCodigo(nome+i); p.setSlug(nome+i); p.setNome(nome+i);
        p.setDescricao("produto exclusivo da auditoria"); p.setFamilia(f); produtos.save(p);
        sku(p,nome+i,Modalidade.PRONTA_ENTREGA);
      }
    });
    var stats = emf.unwrap(SessionFactory.class).getStatistics();
    stats.setStatisticsEnabled(true);
    stats.clear(); catalogo.produtos(nome,null,PageRequest.of(0,1),false);
    long uma = stats.getPrepareStatementCount();
    stats.clear(); var vinte = catalogo.produtos(nome,null,PageRequest.of(0,20),false);
    long muitas = stats.getPrepareStatementCount(); stats.setStatisticsEnabled(false);
    assertThat(vinte.content()).hasSize(20);
    assertThat(muitas).isGreaterThan(uma+20);
    System.out.println("AUDIT catalogo SQL: 1 produto="+uma+", 20 produtos="+muitas);
  }

  @Test void probeConsultasPedidosCrescemPorPedido() {
    tx.executeWithoutResult(t -> skus.findById(pronta.getId()).orElseThrow().setEstoque(25));
    for (int i=0; i<21; i++) comprar(pronta);
    var stats = emf.unwrap(SessionFactory.class).getStatistics(); stats.setStatisticsEnabled(true);
    stats.clear(); fluxo.listar(PageRequest.of(0,1),false);
    long uma = stats.getPrepareStatementCount();
    stats.clear(); var vinte = fluxo.listar(PageRequest.of(0,20),false);
    long muitas = stats.getPrepareStatementCount(); stats.setStatisticsEnabled(false);
    assertThat(vinte.content()).hasSize(20);
    assertThat(muitas).isGreaterThan(uma+30);
    System.out.println("AUDIT pedidos SQL: 1 pedido="+uma+", 20 pedidos="+muitas);
  }
}
