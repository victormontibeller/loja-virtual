package com.loja.virtual.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "eventos_pagamento")
@Getter
@Setter
@NoArgsConstructor
public class EventoPagamento {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 128)
  private String chave;

  @Column(nullable = false)
  private String externoId;

  private boolean processado;
  private int tentativas;
  private Instant recebidoEm;
  private Instant proximaTentativa;
  private String ultimoErro;
}
