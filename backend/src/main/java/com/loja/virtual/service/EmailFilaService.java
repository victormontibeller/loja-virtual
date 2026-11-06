package com.loja.virtual.service;

import com.loja.virtual.gateway.EmailEnvioException;
import com.loja.virtual.model.EmailPendente;
import com.loja.virtual.repository.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmailFilaService {
  private static final int[] ESPERAS = {30, 60, 120, 300};
  private final EmailPendenteRepository emails;
  private final RecuperacaoSenhaRepository recuperacoes;
  private final JdbcTemplate jdbc;
  private final Clock clock;

  @Transactional(readOnly = true)
  public List<UUID> proximos() {
    return emails.proximos(clock.instant());
  }

  @Transactional
  public Optional<Envio> iniciar(UUID id) {
    var e = emails.bloquear(id).orElse(null);
    var agora = clock.instant();
    if (e == null || !("PENDENTE".equals(e.getEstado()) || "ENVIANDO".equals(e.getEstado())))
      return Optional.empty();
    if (!agora.isBefore(e.getExpiraEm())) {
      encerrar(e, "EXPIRADO");
      return Optional.empty();
    }
    if (e.getProximaTentativa().isAfter(agora)
        || (e.getLeaseAte() != null && e.getLeaseAte().isAfter(agora))) return Optional.empty();
    if (e.getTentativas() >= 5) {
      encerrar(e, "FALHA");
      e.setUltimoErro("EMAIL_TENTATIVAS_ESGOTADAS");
      return Optional.empty();
    }
    if (e.getRecuperacaoId() != null) {
      var r = recuperacoes.findById(e.getRecuperacaoId()).orElse(null);
      if (r == null || r.getUsuarioId() == null || r.getEncerradaEm() != null
          || !agora.isBefore(r.getExpiraEm())) {
        encerrar(e, "CANCELADO");
        return Optional.empty();
      }
    }
    if (e.getPayloadCifrado() == null) {
      encerrar(e, "FALHA");
      e.setUltimoErro("EMAIL_CONTEUDO_INVALIDO");
      return Optional.empty();
    }
    e.setEstado("ENVIANDO");
    e.setTentativas(e.getTentativas() + 1);
    e.setLeaseAte(agora.plusSeconds(60));
    e.setLeaseToken(UUID.randomUUID());
    return Optional.of(new Envio(e.getId(), e.getLeaseToken(), e.getPayloadCifrado()));
  }

  @Transactional
  public void concluir(UUID id, UUID lease, EmailEnvioException falha) {
    var e = emails.bloquear(id).orElse(null);
    if (e == null || !"ENVIANDO".equals(e.getEstado()) || !lease.equals(e.getLeaseToken())) return;
    if (falha == null) {
      encerrar(e, "ENVIADO");
      e.setUltimoErro(null);
      return;
    }
    e.setUltimoErro(falha.getCodigo());
    if (!falha.isTransitoria() || e.getTentativas() >= 5) {
      encerrar(e, "FALHA");
      return;
    }
    var proxima = clock.instant().plusSeconds(
        Math.max(ESPERAS[e.getTentativas() - 1], falha.getRetryAfterSegundos()));
    if (!proxima.isBefore(e.getExpiraEm())) {
      encerrar(e, "EXPIRADO");
      return;
    }
    e.setEstado("PENDENTE");
    e.setProximaTentativa(proxima);
    e.setLeaseToken(null);
    e.setLeaseAte(null);
  }

  @Transactional
  public void limparExpirados() {
    var agora = java.sql.Timestamp.from(clock.instant());
    jdbc.update("""
        update emails_pendentes set estado='EXPIRADO',payload_cifrado=null,lease_ate=null,lease_token=null
        where expira_em <= ? and estado in ('PENDENTE','ENVIANDO')
        """, agora);
    // Metadados técnicos por sete dias; conteúdo sensível já foi eliminado ao encerrar.
    var retencao = java.sql.Timestamp.from(clock.instant().minusSeconds(7 * 86400));
    jdbc.update("delete from emails_pendentes where expira_em < ?", retencao);
    jdbc.update("delete from recuperacoes_senha where expira_em < ? and id not in "
        + "(select recuperacao_id from emails_pendentes where recuperacao_id is not null)", retencao);
    jdbc.update("delete from limites_recuperacao where inicio < ?",
        java.sql.Timestamp.from(clock.instant().minusSeconds(2 * 86400)));
  }

  private static void encerrar(EmailPendente e, String estado) {
    e.setEstado(estado);
    e.setPayloadCifrado(null);
    e.setLeaseAte(null);
    e.setLeaseToken(null);
  }

  public record Envio(UUID id, UUID lease, String payloadCifrado) {
    public String chave() { return "recuperacao-senha/" + id; }
    @Override public String toString() { return "Envio[id=" + id + "]"; }
  }
}
