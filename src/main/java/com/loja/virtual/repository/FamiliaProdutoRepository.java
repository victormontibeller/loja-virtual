package com.loja.virtual.repository;

import com.loja.virtual.model.FamiliaProduto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FamiliaProdutoRepository extends JpaRepository<FamiliaProduto, Long> {
    // Métodos adicionais de consulta podem ser definidos aqui, se necessário
}
