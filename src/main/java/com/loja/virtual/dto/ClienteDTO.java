package com.loja.virtual.dto;

import com.loja.virtual.model.Endereco;
import com.loja.virtual.model.enums.StatusCliente;
import java.util.List;

public record ClienteDTO (
        long id,
        String nome,
        String cpfCnpj,
        String email,
        String telefone,
        String dataNascimento, // Formato: "dd/MM/yyyy"
        StatusCliente status, // "ATIVO", "INATIVO", "BLOQUEADO"
        String dataCadastro, // Formato: "dd/MM/yyyy"
        List<Endereco> enderecos // Lista de endereços do cliente
) {}