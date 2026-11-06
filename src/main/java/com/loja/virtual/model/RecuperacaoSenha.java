package com.loja.virtual.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;

@Entity
@Table(name = "recuperacoes_senha")
@Getter
@Setter
@NoArgsConstructor
public class RecuperacaoSenha {
  @Id private UUID id;
  // Solicitações desconhecidas seguem a mesma persistência, mas nunca enviam e-mail.
  @Column(name = "usuario_id") private Long usuarioId;
  @Column(nullable = false, unique = true, length = 64) private String tokenHash;
  @Column(nullable = false) private long versaoSessao;
  @Column(nullable = false) private Instant criadoEm;
  @Column(nullable = false) private Instant expiraEm;
  private Instant encerradaEm;
}
