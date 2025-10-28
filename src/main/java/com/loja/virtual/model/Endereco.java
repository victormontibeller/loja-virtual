package com.loja.virtual.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.loja.virtual.model.enums.Status;
import com.loja.virtual.model.enums.TipoEndereco;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Entity
@Table(name = "enderecos")
public class Endereco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false)
    private String logradouro;

    @Column(nullable = false)
    private String numero;

    private String complemento;

    @Column(nullable = false)
    private String bairro;

    @Column(nullable = false)
    private String cidade;

    @Column(nullable = false)
    private String estado;

    @Column(nullable = false)
    private String cep;

    @Column(nullable = false)
    private LocalDate dataCadastro = LocalDate.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.Ativo; // ATIVO, INATIVO, BLOQUEADO

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoEndereco tipo; // ENTREGA ou COBRANCA

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    @JsonManagedReference
    private Cliente cliente;
}
