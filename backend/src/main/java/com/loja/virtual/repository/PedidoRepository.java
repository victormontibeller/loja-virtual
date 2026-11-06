package com.loja.virtual.repository;

import com.loja.virtual.model.Pedido;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from Pedido p where p.id=:id")
  Optional<Pedido> bloquear(Long id);

  @Query(
      "select p from Pedido p where p.pagamento='APROVADO' and p.producao in"
          + " ('AGUARDANDO','EM_PRODUCAO') and p.cancelado=false and"
          + " p.cancelamentoSolicitado=false")
  Page<Pedido> filaProducao(Pageable p);

  Page<Pedido> findByClienteId(Long id, Pageable p);

  @Query("select distinct p from Pedido p left join fetch p.itens where p.id in :ids")
  List<Pedido> carregarItens(Collection<Long> ids);

  @Query(
      "select p.id from Pedido p where p.reservaAtiva=true and p.expiraEm<:agora and"
          + " p.pagamento='PENDENTE'")
  List<Long> expirados(Instant agora);
}
