package com.loja.virtual.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "tentativas_pagamento")
@Getter
@Setter
@NoArgsConstructor
public class TentativaPagamento {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Long pedidoId;

  @Column(nullable = false, unique = true)
  private String referencia;

  @Column(nullable = false)
  private Long clienteId;

  @Column(nullable = false)
  private String chave;

  @Column(nullable = false)
  private String hashRequisicao;

  @Column(unique = true)
  private String externoId;

  @Column(length = 2000)
  private String checkoutUrl;

  @Column(nullable = false)
  private String estado = "CRIANDO";

  private Instant leaseAte;
  private Instant atualizadoEm;
  private boolean reembolsoSolicitado;

  @Column(length = 36)
  private String reembolsoChave;

  @Version private long versao;
}
