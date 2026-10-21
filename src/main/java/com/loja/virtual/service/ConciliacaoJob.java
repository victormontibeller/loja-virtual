package com.loja.virtual.service;

import com.loja.virtual.gateway.PagamentoGateway;
import com.loja.virtual.repository.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@RequiredArgsConstructor
public class ConciliacaoJob {
  private final EventoPagamentoRepository eventos;
  private final PedidoRepository pedidos;
  private final TentativaPagamentoRepository tentativas;
  private final PedidoService pedidoService;
  private final PagamentoService pagamentos;
  private final CheckoutService checkout;
  private final PagamentoGateway gateway;
  private final TransactionTemplate tx;

  @Scheduled(fixedDelayString = "${loja.conciliacao-ms:30000}")
  public void executar() {
    for (Long id : pedidos.expirados(Instant.now()))
      try {
        pedidoService.expirar(id);
      } catch (RuntimeException e) {
        /* Retry next cycle. */
      }
    if (!gateway.configurado()) return;
    for (var e :
        eventos.findTop50ByProcessadoFalseAndProximaTentativaBeforeOrderById(Instant.now())) {
      boolean ok = false;
      try {
        pagamentos.conciliar(e.getExternoId());
        ok = true;
      } catch (RuntimeException ignored) {
      }
      final boolean sucesso = ok;
      tx.executeWithoutResult(
          s -> {
            var atual = eventos.findById(e.getId());
            if (atual.isEmpty()) return;
            var evento = atual.get();
            evento.setTentativas(evento.getTentativas() + 1);
            evento.setProcessado(sucesso);
            evento.setUltimoErro(sucesso ? null : "CONCILIACAO_PENDENTE");
            evento.setProximaTentativa(
                Instant.now().plusSeconds(Math.min(3600, 30L * evento.getTentativas())));
          });
    }
    for (var t :
        tentativas.findTop100ByEstadoInOrderByAtualizadoEmAsc(
            List.of("CRIANDO", "PENDENTE", "REEMBOLSANDO"))) {
      try {
        if (t.isReembolsoSolicitado()) pagamentos.reembolsar(t);
        else if (t.getExternoId() == null) checkout.enviar(t.getId());
        else pagamentos.conciliar(t.getExternoId());
      } catch (RuntimeException ignored) {
        // Rotate failed attempts so a provider outage cannot starve later checkouts.
        tx.executeWithoutResult(
            s ->
                tentativas
                    .bloquear(t.getId())
                    .ifPresent(atual -> atual.setAtualizadoEm(Instant.now())));
      }
    }
  }
}
