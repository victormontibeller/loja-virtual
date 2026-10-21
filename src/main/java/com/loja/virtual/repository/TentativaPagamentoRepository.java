package com.loja.virtual.repository;

import com.loja.virtual.model.TentativaPagamento;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface TentativaPagamentoRepository extends JpaRepository<TentativaPagamento, Long> {
  Optional<TentativaPagamento> findByClienteIdAndChave(Long clienteId, String chave);

  Optional<TentativaPagamento> findByPedidoId(Long id);

  List<TentativaPagamento> findByPedidoIdIn(Collection<Long> ids);

  Optional<TentativaPagamento> findByReferencia(String referencia);

  Optional<TentativaPagamento> findByExternoId(String id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select t from TentativaPagamento t where t.id=:id")
  Optional<TentativaPagamento> bloquear(Long id);

  List<TentativaPagamento> findTop100ByEstadoInOrderByAtualizadoEmAsc(Collection<String> estados);
}
