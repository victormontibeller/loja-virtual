package com.loja.virtual.mapper;

import com.loja.virtual.dto.EnderecoDTO;
import com.loja.virtual.model.Cliente;
import com.loja.virtual.model.Endereco;

public final class EnderecoMapper {

    private EnderecoMapper() {}

    public static EnderecoDTO toDTO(Endereco e) {
        if (e == null) return null;
        return new EnderecoDTO(
                e.getId(),
                e.getLogradouro(),
                e.getNumero(),
                e.getComplemento(),
                e.getBairro(),
                e.getCidade(),
                e.getEstado(),
                e.getCep(),
                e.getDataCadastro(),
                e.getStatus(),
                e.getTipo(),
                e.getCliente() != null ? e.getCliente().getId() : null
        );
    }

    public static void updateEntity(Endereco e, EnderecoDTO dto) {
        e.setLogradouro(dto.logradouro());
        e.setNumero(dto.numero());
        e.setComplemento(dto.complemento());
        e.setBairro(dto.bairro());
        e.setCidade(dto.cidade());
        e.setEstado(dto.estado());
        e.setCep(dto.cep());
        e.setTipo(dto.tipo());
        e.setStatus(dto.status());
    }

    public static Endereco toEntity(EnderecoDTO dto, Cliente owner) {
        if (dto == null) return null;
        Endereco e = new Endereco();
        if (dto.id() != null) e.setId(dto.id());
        e.setLogradouro(dto.logradouro());
        e.setNumero(dto.numero());
        e.setComplemento(dto.complemento());
        e.setBairro(dto.bairro());
        e.setCidade(dto.cidade());
        e.setEstado(dto.estado());
        e.setCep(dto.cep());
        e.setTipo(dto.tipo());
        e.setStatus(dto.status());
        e.setCliente(owner);
        return e;
    }
}