package com.loja.virtual.repository;

import com.loja.virtual.model.Sku;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface SkuRepository extends JpaRepository<Sku, Long> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from Sku s where s.id=:id")
  Optional<Sku> bloquear(Long id);
}
