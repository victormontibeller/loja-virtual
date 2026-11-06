package com.loja.virtual.repository;

import com.loja.virtual.model.Endereco;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnderecoRepository extends JpaRepository<Endereco, Long> {
  List<Endereco> findAllByClienteIdOrderById(Long clienteId);

  Optional<Endereco> findByIdAndClienteId(Long id, Long clienteId);
}
