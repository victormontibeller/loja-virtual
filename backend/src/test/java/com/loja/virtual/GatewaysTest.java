package com.loja.virtual;

import static org.assertj.core.api.Assertions.*;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.gateway.*;
import com.sun.net.httpserver.HttpServer;
import java.math.*;
import java.net.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import tools.jackson.databind.json.JsonMapper;

class GatewaysTest {
  HttpServer server;
  LojaProperties config;
  JsonMapper json = new JsonMapper();
  ProvedorHttp http = new ProvedorHttp(json);
  AtomicReference<String> body = new AtomicReference<>();
  AtomicReference<String> key = new AtomicReference<>();
  AtomicInteger status = new AtomicInteger(200);
  String response = "{}";
  long delay = 0;
  ExecutorService executor;

  @BeforeEach
  void setup() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    executor = Executors.newCachedThreadPool();
    server.setExecutor(executor);
    server.createContext(
        "/",
        ex -> {
          try {
            body.set(new String(ex.getRequestBody().readAllBytes()));
            key.set(ex.getRequestHeaders().getFirst("X-Idempotency-Key"));
            if (delay > 0) Thread.sleep(delay);
            String result =
                ex.getRequestURI().getPath().contains("preco")
                    ? "{\"pcFinal\":\"11,64\"}"
                    : ex.getRequestURI().getPath().contains("prazo")
                        ? "{\"prazoEntrega\":4}"
                        : response;
            byte[] bytes = result.getBytes();
            ex.getResponseHeaders().set("Content-Type", "application/json");
            ex.sendResponseHeaders(status.get(), bytes.length);
            ex.getResponseBody().write(bytes);
          } catch (Exception ignored) {
          } finally {
            ex.close();
          }
        });
    server.start();
    config = new LojaProperties();
    String url = "http://127.0.0.1:" + server.getAddress().getPort();
    var mp = config.getMercadoPago();
    mp.setBaseUrl(url);
    mp.setToken("test-token");
    mp.setWebhookSecret("test-signature");
    mp.setRecebedorId("receiver");
    var c = config.getCorreios();
    c.setToken("test-token");
    c.setCepOrigem("01001000");
    c.setServicos(List.of("03220"));
    c.setPrecoUrl(url + "/preco");
    c.setPrazoUrl(url + "/prazo");
  }

  @AfterEach
  void stop() {
    server.stop(0);
    executor.shutdownNow();
  }

  @Test
  void criaOrdersComChaveEstavelETotal() {
    response = "{\"id\":\"ORDTST1\",\"checkout_url\":\"https://www.mercadopago.com.br/checkout\"}";
    var gateway = new MercadoPagoGateway(config, http);
    var cmd =
        new PagamentoGateway.Comando(
            "stable-key",
            "test@example.test",
            new BigDecimal("49.90"),
            List.of(new PagamentoGateway.Linha("Peça", 1, new BigDecimal("49.90"))),
            Instant.now().plusSeconds(1800),
            1L);
    gateway.criar(cmd);
    String primeiro = body.get();
    assertThat(json.readTree(primeiro).path("type").asText()).isEqualTo("online");
    assertThat(key.get()).isEqualTo("stable-key");
    gateway.criar(cmd);
    assertThat(body.get()).isEqualTo(primeiro);
    assertThat(primeiro).contains("PT30M", "49.90", "manual");
  }

  @Test
  void correiosSomaVolumesSemEmpilhar() {
    var result =
        new CorreiosGateway(config, http)
            .cotar(
                "20040002",
                List.of(new FreteGateway.Volume(200, 20, 15, 10, 3)),
                LocalDate.of(2026, 10, 12));
    assertThat(result.getFirst().valor()).isEqualByComparingTo("34.92");
    assertThat(result.getFirst().prazoDias()).isEqualTo(4);
  }

  @Test
  void rejeicaoNaoGeraFreteGratis() {
    status.set(401);
    assertThatThrownBy(
            () ->
                new CorreiosGateway(config, http)
                    .cotar(
                        "20040002",
                        List.of(new FreteGateway.Volume(100, 20, 15, 10, 1)),
                        LocalDate.now()))
        .isInstanceOf(OperacaoException.class);
  }

  @Test
  void consultaConfereCamposEReembolsoUsaIdempotencia() {
    response =
        "{\"id\":\"ORDTST1\",\"external_reference\":\"ref\",\"user_id\":\"receiver\",\"currency\":\"BRL\",\"total_amount\":\"49.90\",\"total_paid_amount\":\"49.90\",\"status\":\"processed\"}";
    var g = new MercadoPagoGateway(config, http);
    var s = g.consultar("ORDTST1");
    assertThat(s.liveMode()).isFalse();
    assertThat(s.pago()).isEqualByComparingTo("49.90");
    g.reembolsar("ORDTST1", "stable-refund");
    assertThat(key.get()).isEqualTo("stable-refund");
    assertThat(body.get()).isEqualTo("{}");
  }

  @Test
  void timeoutNaoVazaCorpoOuToken() {
    delay = 13000;
    assertThatThrownBy(() -> new MercadoPagoGateway(config, http).consultar("ORDTST1"))
        .isInstanceOf(OperacaoException.class)
        .hasMessageNotContaining("test-token");
  }

  @Test
  void semCredenciaisFalhaExplicitamente() {
    config.getMercadoPago().setToken("");
    assertThat(new MercadoPagoGateway(config, http).configurado()).isFalse();
    assertThatThrownBy(() -> new MercadoPagoGateway(config, http).consultar("ORDTST1"))
        .isInstanceOf(OperacaoException.class);
  }
}
