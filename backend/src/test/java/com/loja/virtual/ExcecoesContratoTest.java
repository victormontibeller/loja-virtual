package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.loja.virtual.dto.ProdutoInput;
import com.loja.virtual.dto.RegisterDTO;
import com.loja.virtual.dto.SkuInput;
import com.loja.virtual.exception.EntityNotFoundException;
import com.loja.virtual.service.CatalogoService;
import com.loja.virtual.service.CheckoutTransacaoService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class ExcecoesContratoTest extends LojaTestBase {
  private static final long AUSENTE = Long.MAX_VALUE;
  @Autowired CheckoutTransacaoService transacoes;
  @Autowired CatalogoService catalogo;

  private ResultActions executar(MockHttpServletRequestBuilder request) throws Exception {
    // A fixture autentica chamadas diretas; a requisição deve usar somente o próprio Bearer.
    SecurityContextHolder.clearContext();
    return mvc.perform(request);
  }

  @Test
  void skuAusenteNaEdicaoRetorna404ERollbackPreservaProduto() throws Exception {
    auth(admin);
    var original = catalogo.produtoAdmin(pronta.getProduto().getId());
    var sku = original.skus().getFirst();
    var inexistente =
        new SkuInput(
            AUSENTE,
            sku.versao(),
            sku.codigo(),
            sku.material(),
            sku.cor(),
            sku.tamanho(),
            sku.preco(),
            sku.modalidade(),
            sku.ativo(),
            sku.estoque(),
            sku.limitePendentes(),
            sku.limitePorPedido(),
            sku.prazoProducao(),
            sku.pesoGramas(),
            sku.comprimentoCm(),
            sku.larguraCm(),
            sku.alturaCm(),
            sku.imagens(),
            sku.comprimentoPecaCm(),
            sku.larguraPecaCm(),
            sku.alturaPecaCm());
    var edicao =
        new ProdutoInput(
            original.versao(),
            original.codigo(),
            original.slug(),
            "Nome que deve ser revertido",
            original.descricao(),
            original.cuidados(),
            original.acabamento(),
            original.familiaId(),
            original.ativo(),
            original.imagens(),
            List.of(inexistente));
    executar(
            put("/api/admin/produtos/" + original.id())
                .servletPath("/api")
                .header("Authorization", "Bearer " + jwt.generateToken(admin))
                .contentType("application/json")
                .content(json.writeValueAsString(edicao)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NAO_ENCONTRADO"));
    auth(admin);
    assertThat(catalogo.produtoAdmin(original.id())).isEqualTo(original);
  }

  @Test
  void recursosAusentesRetornam404ComEnvelopeSeguro() throws Exception {
    String token = jwt.generateToken(admin);
    for (String caminho :
        List.of(
            "/produtos/slug-inexistente-privado",
            "/admin/produtos/" + AUSENTE,
            "/admin/familias/" + AUSENTE,
            "/admin/pedidos/" + AUSENTE,
            "/me/enderecos/" + AUSENTE,
            "/me/pedidos/" + AUSENTE)) {
      executar(get("/api" + caminho).servletPath("/api").header("Authorization", "Bearer " + token))
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.code").value("NAO_ENCONTRADO"))
          .andExpect(jsonPath("$.message").value("Recurso não encontrado."))
          .andExpect(jsonPath("$.status").value(404));
    }
    for (MockHttpServletRequestBuilder request :
        List.of(
            put("/api/admin/skus/" + AUSENTE + "/estoque").content("{\"estoque\":1,\"versao\":0}"),
            post("/api/admin/pedidos/" + AUSENTE + "/reembolso"),
            post("/api/admin/pedidos/" + AUSENTE + "/producao/iniciar"),
            post("/api/admin/pedidos/" + AUSENTE + "/entrega"))) {
      executar(
              request
                  .servletPath("/api")
                  .header("Authorization", "Bearer " + token)
                  .contentType("application/json"))
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.code").value("NAO_ENCONTRADO"));
    }
  }

  @Test
  void pedidoEEnderecoAlheiosSaoIndistinguiveisDeAusentes() throws Exception {
    var pedido = comprar(pronta);
    String token = jwt.generateToken(b);
    for (String caminho :
        List.of(
            "/me/pedidos/" + pedido.id(),
            "/me/pedidos/" + AUSENTE,
            "/me/enderecos/" + ea.getId(),
            "/me/enderecos/" + AUSENTE)) {
      executar(get("/api" + caminho).servletPath("/api").header("Authorization", "Bearer " + token))
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.code").value("NAO_ENCONTRADO"))
          .andExpect(jsonPath("$.message").value("Recurso não encontrado."));
    }
  }

  @Test
  void tentativaAusenteUsaExcecaoPropriaEmTodosOsPontosAntesSemSupplier() {
    assertThatThrownBy(() -> transacoes.iniciar(AUSENTE))
        .isInstanceOf(EntityNotFoundException.class);
    assertThatThrownBy(() -> transacoes.criado(AUSENTE, null))
        .isInstanceOf(EntityNotFoundException.class);
    assertThatThrownBy(() -> transacoes.falhou(AUSENTE))
        .isInstanceOf(EntityNotFoundException.class);
    assertThatThrownBy(() -> transacoes.pedidoId(AUSENTE))
        .isInstanceOf(EntityNotFoundException.class);
    assertThatThrownBy(() -> fluxo.expirar(AUSENTE)).isInstanceOf(EntityNotFoundException.class);
  }

  @Test
  void regraDeExpedicaoRetorna400SemAlterarPedidoOuReserva() throws Exception {
    var pedido = comprar(pronta);
    executar(
            post("/api/admin/pedidos/" + pedido.id() + "/expedicao")
                .servletPath("/api")
                .header("Authorization", "Bearer " + jwt.generateToken(admin))
                .contentType("application/json")
                .content("{\"rastreamento\":\"AA123456789BR\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALIDO"))
        .andExpect(
            jsonPath("$.message")
                .value(
                    "A expedição exige pagamento aprovado, produção concluída ou dispensada e"
                        + " pedido aguardando envio, sem cancelamento."));
    var atual = pedidos.findById(pedido.id()).orElseThrow();
    assertThat(atual.getEntrega()).isEqualTo("AGUARDANDO");
    assertThat(atual.getPagamento()).isEqualTo("PENDENTE");
    assertThat(atual.isReservaAtiva()).isTrue();
    assertThat(skus.findById(pronta.getId()).orElseThrow().getReservado()).isEqualTo(1);
  }

  @Test
  void emailDuplicadoMantem409SemExporEmail() throws Exception {
    executar(
            post("/api/auth/register")
                .servletPath("/api")
                .contentType("application/json")
                .content(
                    json.writeValueAsString(
                        new RegisterDTO("Comprador", a.getUsername(), "senha-segura-123"))))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONFLITO"))
        .andExpect(jsonPath("$.message").value("Registro duplicado ou operação em conflito."));
  }

  @Test
  void ordenacaoInvalidaNaoRefleteNomeRecebido() throws Exception {
    executar(get("/api/produtos").servletPath("/api").param("sort", "CAMPO_PRIVADO,asc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALIDO"))
        .andExpect(jsonPath("$.message").value("Campo de ordenação inválido."));
  }
}
