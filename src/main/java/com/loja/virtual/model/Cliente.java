package com.loja.virtual.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.loja.virtual.model.enums.StatusCliente;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Entity
@Table(name = "cliente")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @NotBlank(message = "O nome é obrigatório.")
    @Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres.")
    private String nome;

    @NotBlank(message = "O CPF ou CNPJ é obrigatório.")
    @Column(unique = true, length = 20)
    private String cpfcnpj;

    @Email(message = "E-mail inválido")
    @NotBlank(message = "O e-mail é obrigatório.")
    @Column(unique = true)
    private String email;

    @NotBlank(message = "O telefone é obrigatório.")
    @Size(min = 10, max = 15, message = "O telefone deve ter entre 10 e 15 caracteres.")
    private String telefone;

    @Column(nullable = false)
    private LocalDate dataCadastro = LocalDate.now();

    @Past(message = "A data de nascimento deve ser no passado.")
    @NotNull(message = "A data de nascimento é obrigatória.")
    @Column(nullable = false)
    private LocalDate dataNascimento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusCliente status = StatusCliente.Ativo; // ATIVO, INATIVO, BLOQUEADO

    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<Endereco> enderecos = new ArrayList<>();

//   Construtores
//   public Cliente(String nome, String cpfcnpj, String email, String telefone) {
//        this.nome = nome;
//        this.cpfcnpj = cpfcnpj;
//        this.email = email;
//        this.telefone = telefone;
//    }
}
