package com.loja.virtual.repository;

import com.loja.virtual.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    // Métodos adicionais de consulta podem ser definidos aqui, se necessário
}
