package com.loja.virtual.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "skus")
@Getter
@Setter
@NoArgsConstructor
public class Sku {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "produto_id", nullable = false)
  private Produto produto;

  @Column(nullable = false, unique = true)
  private String codigo;

  @Column(nullable = false)
  private String material;

  @Column(nullable = false)
  private String cor;

  @Column(nullable = false)
  private String tamanho;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal preco;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Modalidade modalidade;

  private boolean ativo = true;
  private int estoque;
  private int reservado;
  private int pendentes;
  private int limitePendentes;
  private int limitePorPedido;
  private int prazoProducao;
  private int pesoGramas;
  private int comprimentoCm;
  private int larguraCm;
  private int alturaCm;
  @Column(nullable = false, columnDefinition = "varchar(255)[]")
  private List<String> imagens = new ArrayList<>();

  @Column(precision = 6, scale = 2)
  private BigDecimal comprimentoPecaCm;

  @Column(precision = 6, scale = 2)
  private BigDecimal larguraPecaCm;

  @Column(precision = 6, scale = 2)
  private BigDecimal alturaPecaCm;

  @Version private long versao;
}
