package com.loja.virtual;

import com.loja.virtual.gateway.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;

/** Isolated browser fixture. Exists only on the test classpath, never in the production JAR. */
public class E2eApplication {
  public static void main(String[] args) {
    var app = new SpringApplication(LojaVirtualApplication.class, Fixture.class);
    app.setAdditionalProfiles("test");
    app.setDefaultProperties(
        Map.of(
            "loja.ambiente-teste",
            "true",
            "loja.conciliacao-ms",
            "1000",
            "loja.mercado-pago.recebedor-id",
            "e2e-fixture"));
    app.run(args);
  }

  @TestConfiguration
  static class Fixture {
    @Bean
    @Primary
    PagamentoGateway pagamentoE2e(
        com.loja.virtual.config.LojaProperties config,
        com.loja.virtual.repository.TentativaPagamentoRepository tentativas,
        com.loja.virtual.repository.PedidoRepository pedidos) {
      config.getMercadoPago().setRecebedorId("e2e-fixture");
      return new PagamentoGateway() {
        private final Map<String, Situacao> estados = new ConcurrentHashMap<>();

        public boolean configurado() {
          return true;
        }

        public Criado criar(Comando c) {
          String id = "ORDTST" + c.referencia().replace("-", "");
          estados.put(
              id,
              new Situacao(
                  id,
                  c.referencia(),
                  "e2e-fixture",
                  "BRL",
                  c.total(),
                  c.total(),
                  "processed",
                  false));
          return new Criado(id, "http://localhost:4201/conta/pedidos/" + c.pedidoId());
        }

        public Situacao consultar(String id) {
          if (estados.containsKey(id)) return estados.get(id);
          var t = tentativas.findByExternoId(id).orElseThrow();
          var p = pedidos.findById(t.getPedidoId()).orElseThrow();
          return new Situacao(
              id,
              t.getReferencia(),
              "e2e-fixture",
              "BRL",
              p.getTotal(),
              p.getTotal(),
              "processed",
              false);
        }

        public void reembolsar(String id, String chave) {
          var s = consultar(id);
          estados.put(
              id,
              new Situacao(
                  id,
                  s.referencia(),
                  s.recebedor(),
                  s.moeda(),
                  s.total(),
                  BigDecimal.ZERO,
                  "refunded",
                  false));
        }
      };
    }

    @Bean
    @Primary
    FreteGateway freteE2e() {
      return new FreteGateway() {
        public boolean configurado() {
          return true;
        }

        public List<Opcao> cotar(String cep, List<Volume> volumes, LocalDate dia) {
          return List.of(new Opcao("03220", new BigDecimal("20.00"), 3));
        }
      };
    }
  }
}
