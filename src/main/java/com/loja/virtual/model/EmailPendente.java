package com.loja.virtual.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;

@Entity
@Table(name = "emails_pendentes")
@Getter
@Setter
@NoArgsConstructor
public class EmailPendente {
  @Id private UUID id;
  @Column(name = "recuperacao_id") private UUID recuperacaoId;
  @Column(columnDefinition = "text") private String payloadCifrado;
  @Column(nullable = false, length = 20) private String estado;
  @Column(nullable = false) private int tentativas;
  @Column(nullable = false) private Instant proximaTentativa;
  private Instant leaseAte;
  private UUID leaseToken;
  @Column(nullable = false) private Instant expiraEm;
  @Column(length = 60) private String ultimoErro;
}
