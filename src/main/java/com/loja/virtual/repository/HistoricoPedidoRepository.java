package com.loja.virtual.repository;

import com.loja.virtual.model.HistoricoPedido;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoricoPedidoRepository extends JpaRepository<HistoricoPedido, Long> {
  List<HistoricoPedido> findByPedidoIdOrderById(Long pedidoId);

  List<HistoricoPedido> findByPedidoIdInOrderById(Collection<Long> ids);
}
