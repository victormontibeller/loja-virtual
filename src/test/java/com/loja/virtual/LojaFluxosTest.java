package com.loja.virtual;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.dto.*;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.gateway.*;
import com.loja.virtual.model.*;
import com.loja.virtual.model.enums.*;
import com.loja.virtual.repository.*;
import com.loja.virtual.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;

class LojaFluxosTest extends LojaTestBase {
  @Test
  void permissoesEContratosHttp() throws Exception {
    SecurityContextHolder.clearContext();
    mvc.perform(get("/api/me").servletPath("/api"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("NAO_AUTENTICADO"))
        .andExpect(
            result -> assertThat(result.getResponse().getCharacterEncoding()).isEqualTo("UTF-8"));
    mvc.perform(get("/api/produtos").servletPath("/api")).andExpect(status().isOk());
    mvc.perform(
            get("/api/admin/produtos")
                .servletPath("/api")
                .header("Authorization", "Bearer " + jwt.generateToken(a)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403));
    mvc.perform(
            get("/api/admin/produtos")
                .servletPath("/api")
                .header("Authorization", "Bearer " + jwt.generateToken(admin)))
        .andExpect(status().isOk());
    mvc.perform(
            post("/api/auth/register")
                .servletPath("/api")
                .contentType("application/json")
                .content(
                    "{\"nome\":\"Teste\",\"email\":\"x@example.test\",\"password\":\"test-only-password\",\"clienteId\":1}"))
        .andExpect(status().isBadRequest());
    mvc.perform(
            post("/api/me/enderecos")
                .servletPath("/api")
                .header("Authorization", "Bearer " + jwt.generateToken(a))
                .contentType("application/json")
                .content("{\"id\":1}"))
        .andExpect(status().isBadRequest());
    mvc.perform(
            post("/api/fretes/cotacoes")
                .servletPath("/api")
                .header("Authorization", "Bearer " + jwt.generateToken(a))
                .contentType("application/json")
                .content("{\"enderecoId\":1,\"itens\":[null]}"))
        .andExpect(status().isBadRequest());
    mvc.perform(
            post("/api/fretes/cotacoes")
                .servletPath("/api")
                .header("Authorization", "Bearer " + jwt.generateToken(a))
                .contentType("application/json")
                .content(
                    "{\"enderecoId\":1,\"itens\":[{\"skuId\":1,\"quantidade\":1,\"precoUnitario\":0.01}]}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void cadastroProprioEListaVazia() throws Exception {
    String email = UUID.randomUUID() + "@example.test";
    var result =
        mvc.perform(
                post("/api/auth/register")
                    .servletPath("/api")
                    .contentType("application/json")
                    .content(
                        json.writeValueAsString(
                            Map.of(
                                "nome",
                                "Cliente novo",
                                "email",
                                email,
                                "password",
                                "password-test-only"))))
            .andExpect(status().isCreated())
            .andReturn();
    String token =
        json.readTree(result.getResponse().getContentAsString()).path("accessToken").asText();
    mvc.perform(
            get("/api/me/pedidos").servletPath("/api").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isEmpty());
  }

  @Test
  void perfilPreservaEnderecosEEnderecoAlheioNaoPodeSerUsado() {
    conta.atualizar(new PerfilInput("Nome atualizado", null, "11999999999"));
    assertThat(conta.enderecos()).hasSize(1);
    assertThatThrownBy(() -> conta.endereco(eb.getId()))
        .isInstanceOf(com.loja.virtual.exception.EntityNotFoundException.class);
  }

  @Test
  void produtoInativoBloqueiaCheckout() {
    tx.executeWithoutResult(s -> skus.findById(pronta.getId()).orElseThrow().setAtivo(false));
    assertThatThrownBy(() -> quote(a, ea, pronta))
        .isInstanceOf(com.loja.virtual.exception.OperacaoException.class);
  }

  @Test
  void pedidoMistoSnapshotsEProducao() {
    var p = comprar(pronta, encomenda);
    assertThat(p.total()).isEqualByComparingTo("119.80");
    assertThat(p.prazoPreparacao()).isEqualTo(5);
    auth(admin);
    assertThatThrownBy(() -> fluxo.expedir(p.id(), new ExpedicaoInput("AA123456789BR")))
        .isInstanceOf(OperacaoException.class);
    pagar(p);
    fluxo.produzir(p.id(), false);
    fluxo.produzir(p.id(), true);
    fluxo.expedir(p.id(), new ExpedicaoInput("AA123456789BR"));
    fluxo.entregar(p.id());
    assertThatThrownBy(() -> fluxo.produzir(p.id(), false)).isInstanceOf(OperacaoException.class);
    assertThatThrownBy(() -> pagamentoService.reembolsar(p.id()))
        .isInstanceOf(OperacaoException.class);
    auth(a);
    conta.excluir(ea.getId());
    assertThat(fluxo.obter(p.id(), false).enderecoSnapshot()).contains("Rua Teste");
    assertThat(skus.findById(encomenda.getId()).orElseThrow().getPendentes()).isZero();
    auth(b);
    assertThatThrownBy(() -> fluxo.obter(p.id(), false))
        .isInstanceOf(com.loja.virtual.exception.EntityNotFoundException.class);
  }

  @Test
  void idempotenciaEPrecoDoServidor() {
    var q = quote(a, ea, pronta);
    String key = UUID.randomUUID().toString();
    var p = checkout.criar(key, q);
    assertThat(checkout.criar(key, q).id()).isEqualTo(p.id());
    assertThat(p.itens().getFirst().precoUnitario()).isEqualByComparingTo("49.90");
    assertThatThrownBy(
            () -> checkout.criar(key, new CheckoutInput(q.cotacaoId(), eb.getId(), q.itens())))
        .isInstanceOf(com.loja.virtual.exception.OperacaoException.class);
  }

  @Test
  void ultimaUnidadeConcorrente() throws Exception {
    disputa(pronta);
  }

  @Test
  void limiteEncomendaConcorrente() throws Exception {
    disputa(encomenda);
  }

  void disputa(Sku item) throws Exception {
    var qa = quote(a, ea, item);
    var qb = quote(b, eb, item);
    var inicio = new CountDownLatch(1);
    try (var pool = Executors.newFixedThreadPool(2)) {
      var fs = new ArrayList<Future<Boolean>>();
      for (int n = 0; n < 2; n++) {
        final int i = n;
        fs.add(
            pool.submit(
                () -> {
                  auth(i == 0 ? a : b);
                  inicio.await();
                  try {
                    checkout.criar(UUID.randomUUID().toString(), i == 0 ? qa : qb);
                    return true;
                  } catch (com.loja.virtual.exception.OperacaoException e) {
                    return false;
                  } finally {
                    SecurityContextHolder.clearContext();
                  }
                }));
      }
      inicio.countDown();
      assertThat(fs.get(0).get(20, TimeUnit.SECONDS) ^ fs.get(1).get(20, TimeUnit.SECONDS))
          .isTrue();
    }
    var s = skus.findById(item.getId()).orElseThrow();
    assertThat(
            item.getModalidade() == Modalidade.PRONTA_ENTREGA ? s.getReservado() : s.getPendentes())
        .isEqualTo(1);
  }

  @Test
  void cancelamentoSimultaneoLiberaUmaVez() throws Exception {
    var p = comprar(pronta, encomenda);
    try (var pool = Executors.newFixedThreadPool(2)) {
      var a1 =
          pool.submit(
              () -> {
                auth(a);
                return fluxo.cancelar(p.id());
              });
      var a2 =
          pool.submit(
              () -> {
                auth(a);
                return fluxo.cancelar(p.id());
              });
      a1.get(10, TimeUnit.SECONDS);
      a2.get(10, TimeUnit.SECONDS);
    }
    assertThat(skus.findById(pronta.getId()).orElseThrow().getReservado()).isZero();
    assertThat(skus.findById(encomenda.getId()).orElseThrow().getPendentes()).isZero();
  }

  @Test
  void expiracaoPagamentoTardioSemSaldoExigeRevisao() {
    var p = comprar(pronta);
    tx.executeWithoutResult(
        s -> pedidos.findById(p.id()).orElseThrow().setExpiraEm(Instant.now().minusSeconds(1)));
    fluxo.expirar(p.id());
    fluxo.expirar(p.id());
    var qb = quote(b, eb, pronta);
    checkout.criar(UUID.randomUUID().toString(), qb);
    pagar(p);
    auth(a);
    assertThat(fluxo.obter(p.id(), false).pagamento()).isEqualTo("REVISAO");
    assertThat(skus.findById(pronta.getId()).orElseThrow().getReservado()).isEqualTo(1);
  }

  @Test
  void pagamentoTardioRecuperaCapacidade() {
    var p = comprar(encomenda);
    tx.executeWithoutResult(
        s -> pedidos.findById(p.id()).orElseThrow().setExpiraEm(Instant.now().minusSeconds(1)));
    fluxo.expirar(p.id());
    pagar(p);
    assertThat(fluxo.obter(p.id(), false).pagamento()).isEqualTo("APROVADO");
    assertThat(skus.findById(encomenda.getId()).orElseThrow().getPendentes()).isEqualTo(1);
  }

  @Test
  void eventosDuplicadosForaDeOrdemEReembolso() {
    var p = comprar(pronta, encomenda);
    pagar(p);
    pagar(p);
    pagamento.aplicar(situacao(p, "created"));
    assertThat(skus.findById(pronta.getId()).orElseThrow().getEstoque()).isZero();
    auth(admin);
    pagamentoService.reembolsar(p.id());
    assertThat(fluxo.obter(p.id(), true).pagamento()).isEqualTo("ESTORNADO");
    pagamento.aplicar(situacao(p, "processed"));
    assertThat(skus.findById(pronta.getId()).orElseThrow().getEstoque()).isEqualTo(1);
    assertThat(skus.findById(encomenda.getId()).orElseThrow().getPendentes()).isZero();
  }

  @Test
  void recebedorValorEAssinaturaInvalidosNaoAprovam() {
    var p = comprar(pronta);
    var s = situacao(p, "processed");
    assertThatThrownBy(
            () ->
                pagamento.aplicar(
                    new PagamentoGateway.Situacao(
                        s.id(),
                        s.referencia(),
                        "outro",
                        "BRL",
                        s.total(),
                        s.pago(),
                        s.estado(),
                        false)))
        .isInstanceOf(OperacaoException.class);
    assertThatThrownBy(
            () ->
                pagamento.aplicar(
                    new PagamentoGateway.Situacao(
                        s.id(),
                        s.referencia(),
                        s.recebedor(),
                        "BRL",
                        BigDecimal.ONE,
                        s.pago(),
                        s.estado(),
                        false)))
        .isInstanceOf(OperacaoException.class);
    assertThatThrownBy(() -> webhook.receber(s.id(), "request-test", "ts=0,v1=00"))
        .isInstanceOf(com.loja.virtual.exception.OperacaoException.class);
    assertThat(fluxo.obter(p.id(), false).pagamento()).isEqualTo("PENDENTE");
  }

  @Test
  void assinaturaValidaPersisteApenasUmEvento() throws Exception {
    String id = "ORDTST" + UUID.randomUUID().toString().replace("-", "");
    String ts = Long.toString(Instant.now().getEpochSecond());
    var mac = javax.crypto.Mac.getInstance("HmacSHA256");
    mac.init(new javax.crypto.spec.SecretKeySpec("signature-test-only".getBytes(), "HmacSHA256"));
    String sig =
        "ts="
            + ts
            + ",v1="
            + HexFormat.of()
                .formatHex(
                    mac.doFinal(
                        ("id:" + id.toLowerCase() + ";request-id:request-test;ts:" + ts + ";")
                            .getBytes()));
    long before = eventos.count();
    webhook.receber(id, "request-test", sig);
    webhook.receber(id, "request-test", sig);
    assertThat(eventos.count()).isEqualTo(before + 1);
  }

  @Test
  void recuperaRespostaPerdidaDoProvedorPelaReferencia() {
    var p = comprar(pronta);
    var externo = situacao(p, "processed");
    tx.executeWithoutResult(
        s -> {
          var t = tentativas.findByPedidoId(p.id()).orElseThrow();
          t.setExternoId(null);
          t.setEstado("CRIANDO");
        });
    pagamento.aplicar(externo);
    assertThat(fluxo.obter(p.id(), false).pagamento()).isEqualTo("APROVADO");
    assertThat(tentativas.findByPedidoId(p.id()).orElseThrow().getExternoId())
        .isEqualTo(externo.id());
  }

  @Test
  void checkoutRepetidoConcorrenteNaoDuplica() throws Exception {
    var q = quote(a, ea, pronta);
    String chave = UUID.randomUUID().toString();
    try (var pool = Executors.newFixedThreadPool(2)) {
      var f1 =
          pool.submit(
              () -> {
                auth(a);
                return checkout.criar(chave, q);
              });
      var f2 =
          pool.submit(
              () -> {
                auth(a);
                return checkout.criar(chave, q);
              });
      assertThat(f1.get(20, TimeUnit.SECONDS).id()).isEqualTo(f2.get(20, TimeUnit.SECONDS).id());
    }
    assertThat(skus.findById(pronta.getId()).orElseThrow().getReservado()).isEqualTo(1);
  }

  @Test
  void enderecoAlteradoInvalidaCotacao() {
    var q = quote(a, ea, pronta);
    conta.salvar(
        ea.getId(),
        new EnderecoInput("Rua nova", "2", null, "Centro", "São Paulo", "SP", "01001000"));
    assertThatThrownBy(() -> checkout.criar(UUID.randomUUID().toString(), q))
        .isInstanceOf(com.loja.virtual.exception.OperacaoException.class);
  }

  @Autowired MediaService media;
  @Autowired LojaProperties properties;
  @TempDir java.nio.file.Path mediaTemp;

  @Test
  void imagensSaoValidadasEPersistidas() throws Exception {
    auth(admin);
    properties.setMediaDir(mediaTemp.toString());
    var bytes = new java.io.ByteArrayOutputStream();
    javax.imageio.ImageIO.write(
        new java.awt.image.BufferedImage(2, 2, java.awt.image.BufferedImage.TYPE_INT_RGB),
        "png",
        bytes);
    var url =
        media.salvar(
            new org.springframework.mock.web.MockMultipartFile(
                "arquivo", "../foto.png", "image/png", bytes.toByteArray()));
    assertThat(url).matches("/api/media/[a-f0-9-]{36}\\.png");
    assertThat(media.ler(url.substring("/api/media/".length()), "detalhe").conteudo().exists())
        .isTrue();
    assertThatThrownBy(
            () ->
                media.salvar(
                    new org.springframework.mock.web.MockMultipartFile(
                        "arquivo",
                        "x.svg",
                        "image/svg+xml",
                        "<svg><script>bad</script></svg>".getBytes())))
        .isInstanceOf(OperacaoException.class);
    auth(a);
    assertThatThrownBy(
            () ->
                media.salvar(
                    new org.springframework.mock.web.MockMultipartFile(
                        "arquivo", bytes.toByteArray())))
        .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
  }

  @Test
  void openApiExplicitaContratoDeCheckout() throws Exception {
    SecurityContextHolder.clearContext();
    var result =
        mvc.perform(get("/api/v3/api-docs").servletPath("/api"))
            .andExpect(status().isOk())
            .andReturn();
    var spec = json.readTree(result.getResponse().getContentAsString());
    assertThat(spec.path("paths").path("/checkouts").path("post").path("responses").has("201"))
        .isTrue();
    assertThat(
            spec.path("components")
                .path("schemas")
                .path("PedidoView")
                .path("properties")
                .path("total")
                .path("readOnly")
                .asBoolean())
        .isTrue();
  }
}
