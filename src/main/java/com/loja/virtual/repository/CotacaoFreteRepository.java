package com.loja.virtual.repository;

import com.loja.virtual.model.CotacaoFrete;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CotacaoFreteRepository extends JpaRepository<CotacaoFrete, Long> {
  Optional<CotacaoFrete> findByReferenciaAndClienteId(String referencia, Long clienteId);
}
