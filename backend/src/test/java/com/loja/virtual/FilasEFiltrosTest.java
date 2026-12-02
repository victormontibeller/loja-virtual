package com.loja.virtual;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.loja.virtual.dto.FilaPedido;
import com.loja.virtual.model.Pedido;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class FilasEFiltrosTest extends LojaTestBase {
  @Test
  void modalidadeESaldoDevemCorresponderAoMesmoSkuAtivo() throws Exception {
    pronta.setReservado(pronta.getEstoque());
    String familia = pronta.getProduto().getFamilia().getId().toString();
    var url = "/api/produtos";
    mvc.perform(get(url).servletPath("/api").param("familiaId", familia)
            .param("modalidade", "PRONTA_ENTREGA").param("disponivel", "true"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
    mvc.perform(get(url).servletPath("/api").param("familiaId", familia)
            .param("modalidade", "PRONTA_ENTREGA").param("disponivel", "false"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
    mvc.perform(get(url).servletPath("/api").param("familiaId", familia)
            .param("modalidade", "ENCOMENDA").param("disponivel", "true"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
    encomenda.setPendentes(encomenda.getLimitePendentes());
    mvc.perform(get(url).servletPath("/api").param("familiaId", familia).param("disponivel", "true"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
    pronta.setReservado(0);
    pronta.setLimitePorPedido(0);
    mvc.perform(get(url).servletPath("/api").param("familiaId", familia).param("disponivel", "true"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
    encomenda.setPendentes(0);
    encomenda.setAtivo(false);
    mvc.perform(get(url).servletPath("/api").param("familiaId", familia).param("modalidade", "ENCOMENDA"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
    mvc.perform(get(url).servletPath("/api").param("familiaId", familia))
        .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
    mvc.perform(get(url).servletPath("/api").param("modalidade", "INVALIDA"))
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("REQUISICAO_INVALIDA"));
  }

  @Test
  void resumoEListagemUsamAsMesmasFilas() throws Exception {
    auth(admin);
    var antes = fluxo.resumo();
    pedido("APROVADO", "AGUARDANDO", "AGUARDANDO", false, false);
    pedido("APROVADO", "EM_PRODUCAO", "AGUARDANDO", false, false);
    pedido("APROVADO", "CONCLUIDA", "AGUARDANDO", false, false);
    pedido("APROVADO", "NAO_NECESSARIA", "AGUARDANDO", false, false);
    pedido("APROVADO", "AGUARDANDO", "AGUARDANDO", false, true);
    pedido("REVISAO", "AGUARDANDO_PAGAMENTO", "AGUARDANDO", true, false);
    pedido("REVISAO", "CONCLUIDA", "ENVIADO", false, false);
    pedido("ESTORNADO", "CONCLUIDA", "AGUARDANDO", true, true);
    pedido("REEMBOLSANDO", "CONCLUIDA", "AGUARDANDO", false, true);
    pedido("APROVADO", "CONCLUIDA", "ENVIADO", false, false);
    pedido("APROVADO", "NAO_NECESSARIA", "AGUARDANDO", true, false);
    pedido("PENDENTE", "AGUARDANDO_PAGAMENTO", "AGUARDANDO", false, false);
    var resumo = fluxo.resumo();
    assertThat(resumo.producao()).isEqualTo(antes.producao() + 2);
    assertThat(resumo.expedicao()).isEqualTo(antes.expedicao() + 2);
    assertThat(resumo.analise()).isEqualTo(antes.analise() + 3);
    var bearer = "Bearer " + jwt.generateToken(admin);
    mvc.perform(get("/api/admin/pedidos/resumo").servletPath("/api").header("Authorization", bearer))
        .andExpect(status().isOk()).andExpect(content().json(json.writeValueAsString(resumo)));
    for (var fila : FilaPedido.values()) {
      long esperado = switch (fila) {
        case PRODUCAO -> resumo.producao();
        case EXPEDICAO -> resumo.expedicao();
        case ANALISE -> resumo.analise();
      };
      mvc.perform(get("/api/admin/pedidos").servletPath("/api").header("Authorization", bearer)
              .param("fila", fila.name()).param("size", "1"))
          .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value((int) esperado))
          .andExpect(jsonPath("$.content.length()").value(1));
    }
    mvc.perform(get("/api/admin/producao").servletPath("/api").header("Authorization", bearer))
        .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value((int) resumo.producao()));
    mvc.perform(get("/api/admin/pedidos").servletPath("/api").header("Authorization", bearer)
            .param("fila", "INVALIDA"))
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("REQUISICAO_INVALIDA"));
  }

  @Test
  void filasEResumoExigemAdminNoServicoENaRota() throws Exception {
    assertThatThrownBy(fluxo::resumo).isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> fluxo.fila(FilaPedido.ANALISE, PageRequest.of(0, 10)))
        .isInstanceOf(AccessDeniedException.class);
    SecurityContextHolder.clearContext();
    for (var url : List.of("/api/admin/pedidos/resumo", "/api/admin/pedidos?fila=ANALISE")) {
      mvc.perform(get(url).servletPath("/api")).andExpect(status().isUnauthorized());
      mvc.perform(get(url).servletPath("/api").header("Authorization", "Bearer " + jwt.generateToken(a)))
          .andExpect(status().isForbidden());
    }
  }

  private void pedido(String pagamento, String producao, String entrega,
      boolean cancelado, boolean solicitouCancelamento) {
    var pedido = new Pedido();
    pedido.setCodigo(UUID.randomUUID().toString());
    pedido.setClienteId(a.getCliente().getId());
    pedido.setEnderecoSnapshot("Rua Teste, 1");
    pedido.setEmail(a.getUsername());
    pedido.setSubtotal(BigDecimal.ONE);
    pedido.setFrete(BigDecimal.ZERO);
    pedido.setTotal(BigDecimal.ONE);
    pedido.setCriadoEm(Instant.now());
    pedido.setExpiraEm(Instant.now());
    pedido.setPagamento(pagamento);
    pedido.setProducao(producao);
    pedido.setEntrega(entrega);
    pedido.setCancelado(cancelado);
    pedido.setCancelamentoSolicitado(solicitouCancelamento);
    pedidos.save(pedido);
  }
}
