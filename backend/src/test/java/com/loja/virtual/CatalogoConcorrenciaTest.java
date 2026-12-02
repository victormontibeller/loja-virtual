package com.loja.virtual;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.loja.virtual.dto.*;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.service.CatalogoService;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.context.SecurityContextHolder;

class CatalogoConcorrenciaTest extends LojaTestBase {
  @Autowired CatalogoService catalogo;

  ProdutoInput edicao(ProdutoView p, String nome) {
    return new ProdutoInput(p.versao(), p.codigo(), p.slug(), nome, p.descricao(), p.cuidados(),
        p.acabamento(), p.familiaId(), p.ativo(), p.imagens(), p.skus().stream().map(s ->
        new SkuInput(s.id(), s.versao(), s.codigo(), s.material(), s.cor(), s.tamanho(), s.preco(),
            s.modalidade(), s.ativo(), s.estoque(), s.limitePendentes(), s.limitePorPedido(),
            s.prazoProducao(), s.pesoGramas(), s.comprimentoCm(), s.larguraCm(), s.alturaCm(),
            s.imagens(), s.comprimentoPecaCm(), s.larguraPecaCm(), s.alturaPecaCm())).toList());
  }

  @Test void galeriaEMedidasSaoDaOpcaoEPreservamEmbalagemEClientesLegados() throws Exception {
    auth(admin);
    var original = catalogo.produtoAdmin(pronta.getProduto().getId());
    var body = (tools.jackson.databind.node.ObjectNode) json.valueToTree(edicao(original, original.nome()));
    var opcao = (tools.jackson.databind.node.ObjectNode) body.get("skus").get(0);
    opcao.putArray("imagens").add("/api/media/cc.png").add("/api/media/aa.png");
    opcao.put("comprimentoPecaCm", 4.25).put("larguraPecaCm", 2).put("alturaPecaCm", 1.5);
    var salvo = catalogo.salvar(original.id(), json.treeToValue(body, ProdutoInput.class));
    var publico = catalogo.produto(original.slug());
    assertThat(publico.skus().getFirst().imagens()).containsExactly("/api/media/cc.png", "/api/media/aa.png");
    assertThat(publico.skus().getFirst().comprimentoPecaCm()).isEqualByComparingTo("4.25");
    assertThat(publico.skus().getFirst().comprimentoCm()).isEqualTo(original.skus().getFirst().comprimentoCm());
    assertThat(publico.skus().get(1).imagens()).isEmpty();
    assertThat(publico.skus().get(1).comprimentoPecaCm()).isNull();
    assertThat(publico.imagens()).isEmpty();

    var legado = (tools.jackson.databind.node.ObjectNode) json.valueToTree(edicao(salvo, salvo.nome()));
    var skuLegado = (tools.jackson.databind.node.ObjectNode) legado.get("skus").get(0);
    for (String campo : List.of("imagens", "comprimentoPecaCm", "larguraPecaCm", "alturaPecaCm"))
      skuLegado.remove(campo);
    var preservado = catalogo.salvar(salvo.id(), json.treeToValue(legado, ProdutoInput.class));
    assertThat(preservado.skus().getFirst().imagens()).isEqualTo(publico.skus().getFirst().imagens());
    assertThat(preservado.skus().getFirst().alturaPecaCm()).isEqualByComparingTo("1.50");
  }

  @Test void recusaGaleriaExternaENulaEMedidasIncompletasSemAlterarSku() throws Exception {
    auth(admin);
    var original = catalogo.produtoAdmin(pronta.getProduto().getId());
    var body = (tools.jackson.databind.node.ObjectNode) json.valueToTree(edicao(original, original.nome()));
    var opcao = (tools.jackson.databind.node.ObjectNode) body.get("skus").get(0);
    opcao.putArray("imagens").add("https://example.test/imagem.png").addNull();
    var token = jwt.generateToken(admin);
    mvc.perform(put("/api/admin/produtos/" + original.id()).servletPath("/api")
        .header("Authorization", "Bearer " + token)
        .contentType("application/json").content(json.writeValueAsString(body)))
        .andExpect(status().isBadRequest());
    opcao.putArray("imagens");
    opcao.put("comprimentoPecaCm", 1);
    mvc.perform(put("/api/admin/produtos/" + original.id()).servletPath("/api")
        .header("Authorization", "Bearer " + token)
        .contentType("application/json").content(json.writeValueAsString(body)))
        .andExpect(status().isBadRequest());
    auth(admin);
    assertThat(catalogo.produtoAdmin(original.id())).isEqualTo(original);
  }

  @Test void formularioAnteriorAVendaNaoRestauraEstoque() {
    auth(admin);
    var antigo = catalogo.produtoAdmin(pronta.getProduto().getId());
    auth(a);
    pagar(comprar(pronta));
    auth(admin);
    assertThatThrownBy(() -> catalogo.salvar(antigo.id(), edicao(antigo, "Nome corrigido")))
        .isInstanceOfSatisfying(OperacaoException.class, e ->
            assertThat(e.getCodigo()).isEqualTo("EDICAO_DESATUALIZADA"));
    assertThat(skus.findById(pronta.getId()).orElseThrow().getEstoque()).isZero();
    assertThat(produtos.findById(antigo.id()).orElseThrow().getNome()).isEqualTo(antigo.nome());
    var atual = catalogo.produtoAdmin(antigo.id());
    var salvo = catalogo.salvar(atual.id(), edicao(atual, "Nome corrigido"));
    assertThat(salvo.skus().stream().filter(s -> s.id().equals(pronta.getId())).findFirst().orElseThrow().estoque()).isZero();
    assertThat(salvo.versao()).isGreaterThan(atual.versao());
    assertThat(catalogo.produtoAdmin(salvo.id()).versao()).isEqualTo(salvo.versao());
    assertThat(catalogo.salvar(salvo.id(), edicao(salvo, "Outro nome")).nome()).isEqualTo("Outro nome");
  }

  @Test void ajusteDeEstoqueExigeVersaoAtualEDevolveVersaoAposFlush() {
    auth(admin);
    long versao = skus.findById(pronta.getId()).orElseThrow().getVersao();
    var atualizado = catalogo.estoque(pronta.getId(), new EstoqueInput(2, versao));
    assertThat(atualizado.versao()).isGreaterThan(versao);
    assertThat(atualizado.versao()).isEqualTo(skus.findById(pronta.getId()).orElseThrow().getVersao());
    assertThatThrownBy(() -> catalogo.estoque(pronta.getId(), new EstoqueInput(10, versao)))
        .isInstanceOf(OperacaoException.class);
    assertThat(skus.findById(pronta.getId()).orElseThrow().getEstoque()).isEqualTo(2);
  }

  @Test void httpRecusaEdicaoSemVersaoEPadronizaConflito() throws Exception {
    auth(admin);
    var antigo = catalogo.produtoAdmin(pronta.getProduto().getId());
    var body = json.valueToTree(edicao(antigo, "Nome novo"));
    ((tools.jackson.databind.node.ObjectNode) body).remove("versao");
    mvc.perform(put("/api/admin/produtos/" + antigo.id()).servletPath("/api")
        .header("Authorization", "Bearer " + jwt.generateToken(admin))
        .contentType("application/json").content(json.writeValueAsString(body)))
        .andExpect(status().isBadRequest());
    auth(admin);
    catalogo.salvar(antigo.id(), edicao(antigo, "Nome atual"));
    mvc.perform(put("/api/admin/produtos/" + antigo.id()).servletPath("/api")
        .header("Authorization", "Bearer " + jwt.generateToken(admin))
        .contentType("application/json").content(json.writeValueAsString(edicao(antigo, "Obsoleto"))))
        .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EDICAO_DESATUALIZADA"));
    mvc.perform(put("/api/admin/skus/" + pronta.getId() + "/estoque").servletPath("/api")
        .header("Authorization", "Bearer " + jwt.generateToken(admin))
        .contentType("application/json").content("{\"estoque\":20}"))
        .andExpect(status().isBadRequest());
  }

  @Test void pagamentoConcorrenteAEdicaoNaoRestauraEstoqueNemPerdeConfirmacao() throws Exception {
    var pedido = comprar(pronta);
    auth(admin);
    var original = catalogo.produtoAdmin(pronta.getProduto().getId());
    var estoqueOriginal = original.skus().stream()
        .filter(s -> s.id().equals(pronta.getId())).findFirst().orElseThrow();
    assertThat(estoqueOriginal.estoque()).isEqualTo(1);
    assertThat(estoqueOriginal.reservado()).isEqualTo(1);
    var prontos = new CountDownLatch(2);
    var inicio = new CountDownLatch(1);
    boolean editado;
    try (var pool = Executors.newFixedThreadPool(2)) {
      var pagamento = pool.submit(() -> {
        auth(a);
        try {
          prontos.countDown();
          inicio.await();
          pagar(pedido);
          return true;
        } finally {
          SecurityContextHolder.clearContext();
        }
      });
      var edicao = pool.submit(() -> {
        auth(admin);
        try {
          prontos.countDown();
          inicio.await();
          catalogo.salvar(original.id(), edicao(original, "Nome editado durante pagamento"));
          return true;
        } catch (OperacaoException e) {
          assertThat(e.getStatus()).isEqualTo(409);
          assertThat(e.getCodigo()).isEqualTo("EDICAO_DESATUALIZADA");
          return false;
        } catch (OptimisticLockingFailureException e) {
          return false;
        } finally {
          SecurityContextHolder.clearContext();
        }
      });
      boolean ambosProntos = prontos.await(5, TimeUnit.SECONDS);
      inicio.countDown();
      assertThat(ambosProntos).isTrue();
      assertThat(pagamento.get(20, TimeUnit.SECONDS)).isTrue();
      editado = edicao.get(20, TimeUnit.SECONDS);
    }
    var estoqueFinal = skus.findById(pronta.getId()).orElseThrow();
    assertThat(estoqueFinal.getEstoque()).isZero();
    assertThat(estoqueFinal.getReservado()).isZero();
    var pedidoFinal = pedidos.findById(pedido.id()).orElseThrow();
    assertThat(pedidoFinal.getPagamento()).isEqualTo("APROVADO");
    assertThat(pedidoFinal.isEstoqueBaixado()).isTrue();
    assertThat(pedidoFinal.isReservaAtiva()).isFalse();
    assertThat(produtos.findById(original.id()).orElseThrow().getNome())
        .isEqualTo(editado ? "Nome editado durante pagamento" : original.nome());
  }

  @Test void doisEditoresConcorrentesNaoSobrescrevemUmAoOutro() throws Exception {
    auth(admin);
    var original = catalogo.produtoAdmin(pronta.getProduto().getId());
    var inicio = new CountDownLatch(1);
    try (var pool = Executors.newFixedThreadPool(2)) {
      var tasks = new ArrayList<Future<Boolean>>();
      for (int i=0;i<2;i++) {
        final String nome = "Editor " + i;
        tasks.add(pool.submit(() -> {
          auth(admin); inicio.await();
          try {
            catalogo.salvar(original.id(), edicao(original, nome)); return true;
          } catch (OperacaoException | OptimisticLockingFailureException e) {
            return false;
          } finally { SecurityContextHolder.clearContext(); }
        }));
      }
      inicio.countDown();
      assertThat(tasks.get(0).get(20, TimeUnit.SECONDS) ^ tasks.get(1).get(20, TimeUnit.SECONDS)).isTrue();
    }
  }
}
