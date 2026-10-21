package com.loja.virtual.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "pedidos")
@Getter
@Setter
@NoArgsConstructor
public class Pedido {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String codigo;

  @Column(nullable = false)
  private Long clienteId;

  @Column(nullable = false, length = 4000)
  private String enderecoSnapshot;

  @Column(nullable = false)
  private String email;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal subtotal;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal frete;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal total;

  private String servicoFrete;
  private int prazoPreparacao;
  private int prazoTransito;
  private LocalDate entregaEstimada;

  @Column(nullable = false)
  private Instant criadoEm;

  @Column(nullable = false)
  private Instant expiraEm;

  @Column(nullable = false)
  private String pagamento = "PENDENTE";

  @Column(nullable = false)
  private String producao = "NAO_NECESSARIA";

  @Column(nullable = false)
  private String entrega = "AGUARDANDO";

  private boolean reservaAtiva = true;
  private boolean estoqueBaixado = false;
  private boolean cancelado = false;
  private boolean cancelamentoSolicitado = false;
  private String rastreamento;

  @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL)
  @OrderBy("id")
  private List<ItemPedido> itens = new ArrayList<>();

  @Version private long versao;
}
