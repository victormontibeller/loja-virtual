package com.loja.virtual.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "produtos")
@Getter
@Setter
@NoArgsConstructor
public class Produto {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String codigo;

  @Column(nullable = false, unique = true)
  private String slug;

  @Column(nullable = false)
  private String nome;

  @Column(nullable = false, length = 4000)
  private String descricao;

  private String cuidados;
  private String acabamento;
  private boolean ativo = true;

  @Version private long versao;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "familia_id", nullable = false)
  private Familia familia;

  @ElementCollection
  @CollectionTable(name = "produto_imagens", joinColumns = @JoinColumn(name = "produto_id"))
  @Column(name = "caminho")
  @OrderColumn(name = "posicao")
  private List<String> imagens = new ArrayList<>();

  @OneToMany(mappedBy = "produto", cascade = CascadeType.ALL)
  @OrderBy("id")
  private List<Sku> skus = new ArrayList<>();
}
