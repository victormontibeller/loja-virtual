package com.loja.virtual.service;

import com.loja.virtual.dto.ClienteDTO;
import com.loja.virtual.dto.EnderecoDTO;
import com.loja.virtual.exception.EntityDuplicatedException;
import com.loja.virtual.mapper.EnderecoMapper;
import com.loja.virtual.model.Cliente;
import com.loja.virtual.model.Endereco;
import com.loja.virtual.repository.ClienteRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public List<ClienteDTO> buscarTodos() {
        List<Cliente> clientes = clienteRepository.findAll();
        if (clientes.isEmpty()) {
            throw new EntityNotFoundException("Nenhum cliente encontrado.");
        }
        return clientes.stream().map(this::toDTO).toList();
    }

    public ClienteDTO buscarPorId(long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado com o ID: " + id));
        return toDTO(cliente);
    }

    @Transactional
    public ClienteDTO criarCliente(ClienteDTO clienteDTO) {
        if (clienteRepository.findByCpfCnpj(clienteDTO.cpfCnpj()).isPresent()) {
            throw new EntityDuplicatedException("CPF já cadastrado: " + clienteDTO.cpfCnpj());
        }
        Cliente cliente = toEntity(clienteDTO);
        clienteRepository.save(cliente);
        return toDTO(cliente);
    }

    @Transactional
    public void excluirCliente(long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado com o ID: " + id));
        clienteRepository.deleteById(id);
    }

    public ClienteDTO toDTO(Cliente cliente) {
        List<EnderecoDTO> enderecos = cliente.getEnderecos().stream()
                .map(EnderecoMapper::toDTO)
                .toList();

        return new ClienteDTO(
                cliente.getId(),
                cliente.getNome(),
                cliente.getCpfCnpj(),
                cliente.getEmail(),
                cliente.getTelefone(),
                cliente.getDataCadastro(), // Formato: "dd/MM/yyyy"
                cliente.getDataNascimento(), // Formato: "dd/MM/yyyy"
                cliente.getStatus(),
                enderecos);
    }

    public Cliente toEntity(ClienteDTO clienteDTO) {
        Cliente cliente;
        if (clienteDTO.id() != null) {
            cliente = clienteRepository.findById(clienteDTO.id()).orElseThrow(
                    () -> new EntityNotFoundException("Cliente não encontrado com o ID: " + clienteDTO.id()));
        } else {
            cliente = new Cliente();
        }
        cliente.setNome(clienteDTO.nome());
        cliente.setCpfCnpj(clienteDTO.cpfCnpj());
        cliente.setEmail(clienteDTO.email());
        cliente.setTelefone(clienteDTO.telefone());
        cliente.setDataNascimento(clienteDTO.dataNascimento());
        cliente.setStatus(clienteDTO.status());

        // Reconstrói endereços
        cliente.getEnderecos().clear();
        if (clienteDTO.enderecos() != null) {
            clienteDTO.enderecos().forEach(edto -> {
                Endereco e = EnderecoMapper.toEntity(edto, cliente);
                cliente.getEnderecos().add(e);
            });
        }
        return cliente;
    }

}
