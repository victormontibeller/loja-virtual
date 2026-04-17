package com.loja.virtual.repository;

import com.loja.virtual.model.Endereco;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EnderecoRepository extends JpaRepository<Endereco, Long> {

    <Optional> Endereco findByClienteId(Long clienteId);
}
