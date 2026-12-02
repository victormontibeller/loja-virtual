package com.loja.virtual;

import static org.assertj.core.api.Assertions.*;
import com.loja.virtual.model.*;
import com.loja.virtual.service.CatalogoService;
import jakarta.persistence.EntityManagerFactory;
import java.util.*;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

class ListagensQueryTest extends LojaTestBase {
  @Autowired CatalogoService catalogo;
  @Autowired EntityManagerFactory emf;

  @Test void catalogoCarregaAssociacoesEmLoteSemPerderPaginaOuFiltro() {
    String prefixo = "listagem-" + UUID.randomUUID();
    tx.executeWithoutResult(t -> {
      var f = familias.findById(pronta.getProduto().getFamilia().getId()).orElseThrow();
      for (int i=0;i<21;i++) {
        var p = new Produto(); p.setCodigo(prefixo+i); p.setSlug(prefixo+i); p.setNome(prefixo);
        p.setDescricao("Teste de paginação"); p.setFamilia(f); produtos.save(p);
        p.getImagens().add("/api/media/" + UUID.randomUUID() + ".png");
        sku(p,prefixo+i,Modalidade.PRONTA_ENTREGA)
            .setImagens(List.of("/api/media/aa.png", "/api/media/bb.png"));
      }
    });
    var stats = emf.unwrap(SessionFactory.class).getStatistics();
    stats.setStatisticsEnabled(true);
    try {
      stats.clear(); catalogo.produtos(prefixo, null, null, false, PageRequest.of(0,1));
      long uma = stats.getPrepareStatementCount();
      stats.clear(); var pagina = catalogo.produtos(prefixo, null, null, false, PageRequest.of(0,20));
      long vinte = stats.getPrepareStatementCount();
      assertThat(vinte).isEqualTo(uma).isLessThanOrEqualTo(4);
      assertThat(pagina.totalElements()).isEqualTo(21); assertThat(pagina.totalPages()).isEqualTo(2);
      assertThat(pagina.content()).hasSize(20).allSatisfy(p -> {
        assertThat(p.imagens()).hasSize(1); assertThat(p.skus()).hasSize(1); assertThat(p.familia()).isNotBlank();
        assertThat(p.skus().getFirst().imagens()).containsExactly("/api/media/aa.png", "/api/media/bb.png");
      });
      var segunda = catalogo.produtos(prefixo, null, null, false, PageRequest.of(1,20));
      assertThat(segunda.content()).hasSize(1);
      assertThat(pagina.content().stream().map(p -> p.id()).toList()).doesNotContain(segunda.content().getFirst().id());
      assertThat(catalogo.produtos("inexistente-" + prefixo, null, null, false, PageRequest.of(0,20)).content()).isEmpty();
      System.out.println("REGRESSION catalogo SQL: 1="+uma+", 20="+vinte);
    } finally { stats.setStatisticsEnabled(false); }
  }

  @Test void pedidosCarregamItensHistoricoETentativasEmLoteComEscopo() {
    tx.executeWithoutResult(t -> skus.findById(pronta.getId()).orElseThrow().setEstoque(25));
    for (int i=0;i<21;i++) comprar(pronta);
    var stats = emf.unwrap(SessionFactory.class).getStatistics(); stats.setStatisticsEnabled(true);
    try {
      stats.clear(); fluxo.listar(PageRequest.of(0,1),false); long uma = stats.getPrepareStatementCount();
      stats.clear(); var pagina = fluxo.listar(PageRequest.of(0,20),false); long vinte = stats.getPrepareStatementCount();
      assertThat(vinte).isEqualTo(uma).isLessThanOrEqualTo(5);
      assertThat(pagina.totalElements()).isEqualTo(21);
      assertThat(pagina.content()).hasSize(20).allSatisfy(p -> {
        assertThat(p.itens()).hasSize(1); assertThat(p.historico()).hasSize(1);
        assertThat(p.checkoutUrl()).isNotBlank(); assertThat(p.clienteId()).isEqualTo(a.getCliente().getId());
        assertThat(p.reservaAtiva()).isTrue();
      });
      auth(b);
      assertThat(fluxo.listar(PageRequest.of(0,20),false).content()).isEmpty();
      System.out.println("REGRESSION pedidos SQL: 1="+uma+", 20="+vinte);
    } finally { stats.setStatisticsEnabled(false); }
  }
}
