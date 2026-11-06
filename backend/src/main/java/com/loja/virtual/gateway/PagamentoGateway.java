package com.loja.virtual.gateway;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface PagamentoGateway {
  boolean configurado();

  Criado criar(Comando c);

  Situacao consultar(String id);

  void reembolsar(String id, String chave);

  record Linha(String titulo, int quantidade, BigDecimal preco) {}

  record Comando(
      String referencia,
      String email,
      BigDecimal total,
      List<Linha> itens,
      Instant expiraEm,
      Long pedidoId) {}

  record Criado(String id, String checkoutUrl) {}

  record Situacao(
      String id,
      String referencia,
      String recebedor,
      String moeda,
      BigDecimal total,
      BigDecimal pago,
      String estado,
      boolean liveMode) {}
}
