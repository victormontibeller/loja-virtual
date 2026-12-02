package com.loja.virtual.repository;

import com.loja.virtual.dto.ResumoPedidosView;
import com.loja.virtual.model.Pedido;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
  String EM_ATENDIMENTO = "p.pagamento='APROVADO' and p.entrega='AGUARDANDO'"
      + " and p.cancelado=false and p.cancelamentoSolicitado=false";
  String PRODUCAO = EM_ATENDIMENTO + " and p.producao in ('AGUARDANDO','EM_PRODUCAO')";
  String EXPEDICAO = EM_ATENDIMENTO + " and p.producao in ('NAO_NECESSARIA','CONCLUIDA')";
  String ANALISE = "p.pagamento='REVISAO' or (p.pagamento='APROVADO' and p.cancelamentoSolicitado=true)";

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from Pedido p where p.id=:id")
  Optional<Pedido> bloquear(Long id);

  @Query("select p from Pedido p where " + PRODUCAO)
  Page<Pedido> filaProducao(Pageable p);

  @Query("select p from Pedido p where " + EXPEDICAO)
  Page<Pedido> filaExpedicao(Pageable p);

  @Query("select p from Pedido p where " + ANALISE)
  Page<Pedido> filaAnalise(Pageable p);

  @Query("select new com.loja.virtual.dto.ResumoPedidosView("
      + "count(p) filter (where " + PRODUCAO + "), "
      + "count(p) filter (where " + EXPEDICAO + "), "
      + "count(p) filter (where " + ANALISE + ")) from Pedido p")
  ResumoPedidosView resumo();

  Page<Pedido> findByClienteId(Long id, Pageable p);

  @Query("select distinct p from Pedido p left join fetch p.itens where p.id in :ids")
  List<Pedido> carregarItens(Collection<Long> ids);

  @Query(
      "select p.id from Pedido p where p.reservaAtiva=true and p.expiraEm<:agora and"
          + " p.pagamento='PENDENTE'")
  List<Long> expirados(Instant agora);
}
