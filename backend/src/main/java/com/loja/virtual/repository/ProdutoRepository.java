package com.loja.virtual.repository;

import com.loja.virtual.model.Produto;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface ProdutoRepository
    extends JpaRepository<Produto, Long>, JpaSpecificationExecutor<Produto> {
  Optional<Produto> findBySlug(String slug);

  boolean existsByCodigo(String codigo);

  // Fetch one collection at a time, after pagination, to avoid Cartesian products.
  @Query("select distinct p from Produto p join fetch p.familia left join fetch p.imagens where p.id in :ids")
  List<Produto> carregarFamiliasEImagens(Collection<Long> ids);

  @Query("select distinct p from Produto p left join fetch p.skus where p.id in :ids")
  List<Produto> carregarSkus(Collection<Long> ids);
}
