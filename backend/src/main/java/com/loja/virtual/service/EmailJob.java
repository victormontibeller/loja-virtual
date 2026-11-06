package com.loja.virtual.service;

import com.loja.virtual.gateway.*;
import lombok.RequiredArgsConstructor;
import org.slf4j.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmailJob {
  private static final Logger LOG = LoggerFactory.getLogger(EmailJob.class);
  private final EmailFilaService fila;
  private final EmailCriptografia criptografia;
  private final EmailGateway gateway;

  @Scheduled(fixedDelayString = "${loja.recuperacao.intervalo-ms:5000}",
      initialDelayString = "${loja.recuperacao.intervalo-ms:5000}", scheduler = "emailTaskScheduler")
  public void executar() {
    fila.limparExpirados();
    if (!gateway.configurado() || !criptografia.configurada()) return;
    for (var id : fila.proximos()) {
      try {
        var envio = fila.iniciar(id);
        if (envio.isEmpty()) continue;
        EmailEnvioException falha = null;
        try {
          gateway.enviar(criptografia.decifrar(envio.get().payloadCifrado()), envio.get().chave());
        } catch (EmailEnvioException e) {
          falha = e;
        } catch (RuntimeException e) {
          falha = new EmailEnvioException("EMAIL_FALHA_INTERNA", true, 0);
        }
        fila.concluir(id, envio.get().lease(), falha);
        if (falha != null) LOG.warn("Envio de email {}: {}", id, falha.getCodigo());
      } catch (RuntimeException e) {
        // O lease permite retomar após falha local sem manter locks durante o HTTP.
        LOG.warn("Envio de email {}: EMAIL_PROCESSAMENTO_PENDENTE", id);
      }
    }
  }
}
