package com.loja.virtual.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "itens_pedido")
@Getter
@Setter
@NoArgsConstructor
public class ItemPedido {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "pedido_id", nullable = false)
  private Pedido pedido;

  @Column(nullable = false)
  private Long skuId;

  @Column(nullable = false, length = 600)
  private String descricao;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Modalidade modalidade;

  private int quantidade;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal precoUnitario;
}
