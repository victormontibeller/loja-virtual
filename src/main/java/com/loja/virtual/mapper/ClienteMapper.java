package com.loja.virtual.mapper;

import com.loja.virtual.dto.ClienteDTO;
import com.loja.virtual.dto.EnderecoDTO;
import com.loja.virtual.model.Cliente;
import com.loja.virtual.model.Endereco;

import java.util.List;

public final class ClienteMapper {

    private ClienteMapper() {}

    public static ClienteDTO toDTO(Cliente cliente) {
        if (cliente == null) return null;
        List<EnderecoDTO> enderecos = cliente.getEnderecos().stream()
                .map(EnderecoMapper::toDTO)
                .toList();

        return new ClienteDTO(
                cliente.getId(),
                cliente.getNome(),
                cliente.getCpfCnpj(),
                cliente.getEmail(),
                cliente.getTelefone(),
                cliente.getDataCadastro(),
                cliente.getDataNascimento(),
                cliente.getStatus(),
                enderecos);
    }

    public static void updateEntity(Cliente cliente, ClienteDTO dto) {
        cliente.setNome(dto.nome());
        cliente.setCpfCnpj(dto.cpfCnpj());
        cliente.setEmail(dto.email());
        cliente.setTelefone(dto.telefone());
        cliente.setDataNascimento(dto.dataNascimento());
        cliente.setStatus(dto.status());

        cliente.getEnderecos().clear();
        if (dto.enderecos() != null) {
            dto.enderecos().forEach(edto -> {
                Endereco e = EnderecoMapper.toEntity(edto, cliente);
                cliente.getEnderecos().add(e);
            });
        }
    }

    public static Cliente toEntity(ClienteDTO dto) {
        if (dto == null) return null;
        Cliente cliente = new Cliente();
        updateEntity(cliente, dto);
        return cliente;
    }
}
