package com.loja.virtual.repository;

import com.loja.virtual.model.EventoPagamento;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoPagamentoRepository extends JpaRepository<EventoPagamento, Long> {
  boolean existsByChave(String chave);

  List<EventoPagamento> findTop50ByProcessadoFalseAndProximaTentativaBeforeOrderById(
      java.time.Instant agora);
}
