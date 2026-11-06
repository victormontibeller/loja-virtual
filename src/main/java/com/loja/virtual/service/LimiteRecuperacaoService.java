package com.loja.virtual.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.*;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@RequiredArgsConstructor
public class LimiteRecuperacaoService {
  private final JdbcTemplate jdbc;
  private final Clock clock;

  // Commit próprio: uma tentativa inválida de redefinição também consome o limite.
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public boolean permitir(String escopo, String identificador, int janelaSegundos,
      int maximo, int intervaloSegundos) {
    var agora = clock.instant();
    String chave = escopo + ":" + hash(identificador);
    jdbc.update("insert into limites_recuperacao(chave,inicio,quantidade) values (?,?,0) on conflict do nothing",
        chave, Timestamp.from(agora));
    var estado = jdbc.queryForObject(
        "select inicio,ultimo_permitido,quantidade from limites_recuperacao where chave=? for update",
        (r, n) -> new Estado(r.getTimestamp(1).toInstant(),
            r.getTimestamp(2) == null ? null : r.getTimestamp(2).toInstant(), r.getInt(3)), chave);
    boolean novaJanela = !agora.isBefore(estado.inicio().plusSeconds(janelaSegundos));
    int quantidade = novaJanela ? 0 : estado.quantidade();
    if (quantidade >= maximo || (estado.ultimo() != null
        && agora.isBefore(estado.ultimo().plusSeconds(intervaloSegundos)))) return false;
    jdbc.update("update limites_recuperacao set inicio=?,ultimo_permitido=?,quantidade=? where chave=?",
        Timestamp.from(novaJanela ? agora : estado.inicio()), Timestamp.from(agora), quantidade + 1, chave);
    return true;
  }

  static String hash(String valor) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(valor.getBytes(StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 indisponível.");
    }
  }

  private record Estado(Instant inicio, Instant ultimo, int quantidade) {}
}
