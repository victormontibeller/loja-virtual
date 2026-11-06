package com.loja.virtual.repository;

import com.loja.virtual.model.EmailPendente;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface EmailPendenteRepository extends JpaRepository<EmailPendente, UUID> {
  @Query(value = """
      select id from emails_pendentes where
      (estado = 'PENDENTE' and proxima_tentativa <= :agora)
      or (estado = 'ENVIANDO' and lease_ate <= :agora)
      order by proxima_tentativa, id limit 20
      """, nativeQuery = true)
  List<UUID> proximos(Instant agora);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from EmailPendente e where e.id = :id")
  Optional<EmailPendente> bloquear(UUID id);

  @Modifying
  @Query(value = """
      update emails_pendentes set estado = 'CANCELADO', payload_cifrado = null,
        lease_ate = null, lease_token = null
      where recuperacao_id in (select id from recuperacoes_senha where usuario_id = :usuarioId)
      and estado in ('PENDENTE', 'ENVIANDO')
      """, nativeQuery = true)
  void cancelarDoUsuario(Long usuarioId);
}
