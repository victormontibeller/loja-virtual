package com.loja.virtual.service;

import com.loja.virtual.dto.*;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.gateway.PagamentoGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CheckoutService {
  private final CheckoutTransacaoService transacoes;
  private final CotacaoService cotacoes;
  private final PagamentoGateway gateway;
  private final PedidoService pedidos;

  public PedidoView criar(String chave, CheckoutInput d) {
    if (chave == null || !chave.matches("[A-Za-z0-9_-]{16,100}"))
      throw OperacaoException.invalida(
          "Informe uma chave de idempotência de 16 a 100 caracteres alfanuméricos, hífens ou"
              + " sublinhados.");
    var existente = transacoes.existente(chave, d);
    Long id;
    if (existente.isPresent()) id = existente.get().getId();
    else {
      if (!gateway.configurado()) throw OperacaoException.indisponivel("PAGAMENTO_NAO_CONFIGURADO");
      try {
        var contexto = cotacoes.revalidar(d);
        id = transacoes.reservar(chave, d, contexto);
      } catch (RuntimeException e) {
        var concorrente = transacoes.existente(chave, d);
        if (concorrente.isEmpty()) throw e;
        id = concorrente.get().getId();
      }
    }
    enviar(id);
    return pedidos.obter(transacoes.pedidoId(id), false);
  }

  public void enviar(Long id) {
    var envio = transacoes.iniciar(id);
    if (envio.isEmpty()) return;
    try {
      var resultado = gateway.criar(envio.get().comando());
      transacoes.criado(id, resultado);
    } catch (RuntimeException e) {
      transacoes.falhou(id);
      throw e;
    }
  }
}
