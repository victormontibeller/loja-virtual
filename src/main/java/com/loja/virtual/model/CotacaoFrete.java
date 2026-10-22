package com.loja.virtual.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "cotacoes_frete")
@Getter
@Setter
@NoArgsConstructor
public class CotacaoFrete {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String referencia;

  @Column(nullable = false)
  private Long clienteId;

  @Column(nullable = false)
  private Long enderecoId;

  @Column(nullable = false)
  private String hashCarrinho;

  @Column(nullable = false)
  private String hashEndereco;

  @Column(nullable = false)
  private String servico;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal valor;

  private int prazoDias;
  private Instant expiraEm;
  private boolean utilizada;
}
