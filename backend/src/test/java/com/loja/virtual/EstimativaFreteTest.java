package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.loja.virtual.dto.EstimativaFreteInput;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.gateway.FreteGateway;
import com.loja.virtual.model.enums.Status;
import com.loja.virtual.repository.CotacaoFreteRepository;
import com.loja.virtual.service.CalendarioService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class EstimativaFreteTest extends LojaTestBase {
  @Autowired CotacaoFreteRepository registros;
  @Autowired CalendarioService calendario;
  @MockitoBean(name = "fakeFrete") FreteGateway frete;

  @BeforeEach
  void visitante() {
    SecurityContextHolder.clearContext();
  }

  private ResultActions estimar(Object entrada) throws Exception {
    return mvc.perform(post("/api/fretes/estimativas").servletPath("/api")
        .contentType("application/json").content(json.writeValueAsString(entrada)));
  }

  @Test
  void estimaParaVisitanteComEmbalagemEDataDePostagemSemReservarOuCriarCotacao() throws Exception {
    tx.executeWithoutResult(t -> skus.findById(encomenda.getId()).orElseThrow().setLimitePendentes(3));
    long cotacoesAntes = registros.count();
    var volume = new FreteGateway.Volume(100, 20, 15, 10, 2);
    var postagem = calendario.somarUteis(calendario.hoje(), 5);
    when(frete.cotar("01001000", List.of(volume), postagem)).thenAnswer(chamada -> {
      assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
      return List.of(new FreteGateway.Opcao("03220", new BigDecimal("40.00"), 3));
    });
    estimar(new EstimativaFreteInput("01001000", encomenda.getId(), 2))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].servico").value("03220"))
        .andExpect(jsonPath("$[0].valor").value(40.00))
        .andExpect(jsonPath("$[0].prazoDias").value(3))
        .andExpect(jsonPath("$[0].prazoPreparacao").value(5))
        .andExpect(jsonPath("$[0].entregaEstimada").value(postagem.plusDays(3).toString()))
        .andExpect(jsonPath("$[0].referencia").doesNotExist());
    assertThat(registros.count()).isEqualTo(cotacoesAntes);
    assertThat(skus.findById(encomenda.getId()).orElseThrow().getPendentes()).isZero();
    mvc.perform(post("/api/fretes/cotacoes").servletPath("/api")
        .contentType("application/json").content("{}")).andExpect(status().isUnauthorized());
  }

  @Test
  void rejeitaEntradaInvalidaSaldoInsuficienteEFamiliaOcultaAntesDoProvedor() throws Exception {
    Long skuId = pronta.getId();
    estimar(java.util.Map.of("cep", "01001000", "skuId", skuId)).andExpect(status().isBadRequest());
    estimar(new EstimativaFreteInput("01001-000", skuId, 1)).andExpect(status().isBadRequest());
    estimar(new EstimativaFreteInput("01001000", skuId, 0)).andExpect(status().isBadRequest());
    estimar(new EstimativaFreteInput("01001000", skuId, 101)).andExpect(status().isBadRequest());
    estimar(java.util.Map.of("cep","01001000", "skuId",skuId, "quantidade",1, "valor",1))
        .andExpect(status().isBadRequest());
    estimar(new EstimativaFreteInput("01001000", skuId, 2))
        .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SALDO_INSUFICIENTE"));
    tx.executeWithoutResult(t -> skus.findById(skuId).orElseThrow()
        .getProduto().getFamilia().setStatus(Status.INATIVO));
    estimar(new EstimativaFreteInput("01001000", skuId, 1)).andExpect(status().isNotFound());
    verifyNoInteractions(frete);
  }

  @Test
  void rejeitaSkuEQuantidadeFracionariosAntesDeConsultarFrete() throws Exception {
    long id = pronta.getId();
    var entradas = List.of(
        """
        {"cep":"01001000","skuId":%d,"quantidade":1.5}
        """.formatted(id),
        """
        {"cep":"01001000","skuId":%d.5,"quantidade":1}
        """.formatted(id));
    for (String entrada : entradas) {
      mvc.perform(post("/api/fretes/estimativas").servletPath("/api")
              .contentType("application/json").content(entrada))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.code").value("JSON_INVALIDO"));
    }
    verifyNoInteractions(frete);
  }

  @Test
  void retornaIndisponibilidadeDoProvedor() throws Exception {
    when(frete.cotar(anyString(), anyList(), any()))
        .thenThrow(OperacaoException.indisponivel("FRETE_NAO_CONFIGURADO"));
    estimar(new EstimativaFreteInput("01001000", pronta.getId(), 1))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.code").value("FRETE_NAO_CONFIGURADO"));
  }
}
