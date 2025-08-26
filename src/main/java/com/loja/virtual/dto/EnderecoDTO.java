package com.loja.virtual.dto;

import com.loja.virtual.model.enums.TipoEndereco;

public record EnderecoDTO (

    Long id,
    String logradouro,
    String numero,
    String complemento,
    String bairro,
    String cidade,
    String estado,
    String cep,
    TipoEndereco tipo, // "ENTREGA" ou "COBRANCA"
    Long clienteId
)  {}