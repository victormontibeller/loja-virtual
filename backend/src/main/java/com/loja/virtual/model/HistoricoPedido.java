package com.loja.virtual.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "historico_pedido")
@Getter
@Setter
@NoArgsConstructor
public class HistoricoPedido {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Long pedidoId;

  @Column(nullable = false)
  private String acao;

  private Long usuarioId;

  @Column(nullable = false)
  private Instant criadoEm;
}
