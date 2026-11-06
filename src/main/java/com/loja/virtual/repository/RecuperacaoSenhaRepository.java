package com.loja.virtual.repository;

import com.loja.virtual.model.RecuperacaoSenha;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface RecuperacaoSenhaRepository extends JpaRepository<RecuperacaoSenha, UUID> {
  @Query("select r.usuarioId from RecuperacaoSenha r where r.tokenHash = :hash")
  Optional<Long> usuarioDoToken(String hash);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select r from RecuperacaoSenha r where r.tokenHash = :hash")
  Optional<RecuperacaoSenha> bloquearPorHash(String hash);

  @Modifying
  @Query("update RecuperacaoSenha r set r.encerradaEm = :agora where r.usuarioId = :usuarioId and r.encerradaEm is null")
  void encerrarDoUsuario(Long usuarioId, Instant agora);
}
