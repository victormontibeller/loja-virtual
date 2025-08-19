package com.loja.virtual.dto;

import com.loja.virtual.model.enums.TipoEndereco;

public record EnderecoDTO (

    long id,
    String logradouro,
    String numero,
    String complemento,
    String bairro,
    String cidade,
    String estado,
    String cep,
    TipoEndereco tipo, // "ENTREGA" ou "COBRANCA"
    long clienteId // ID do cliente associado a este endereço
)  {}