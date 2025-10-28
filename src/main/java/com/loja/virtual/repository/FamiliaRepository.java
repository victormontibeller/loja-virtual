package com.loja.virtual.repository;

import com.loja.virtual.model.Familia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FamiliaRepository extends JpaRepository<Familia, Long> {

    Optional<Familia> findByCodigo(String codigo);
}
