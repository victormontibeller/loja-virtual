package com.loja.virtual.service;

import com.loja.virtual.dto.ClienteDTO;
import com.loja.virtual.model.Cliente;
import com.loja.virtual.repository.ClienteRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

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
        return new ClienteDTO(
                cliente.getId(),
                cliente.getNome(),
                cliente.getCpfcnpj(),
                cliente.getEmail(),
                cliente.getTelefone(),
                cliente.getDataNascimento().toString(), // Formato: "dd/MM/yyyy"
                cliente.getStatus(),
                cliente.getDataCadastro().toString(), // Formato: "dd/MM/yyyy"
                cliente.getEnderecos());
    }

    public Cliente toEntity(ClienteDTO clienteDTO) {
        Cliente cliente = new Cliente();
        cliente.setId(clienteDTO.id());
        cliente.setNome(clienteDTO.nome());
        cliente.setCpfcnpj(clienteDTO.cpfCnpj());
        cliente.setEmail(clienteDTO.email());
        cliente.setTelefone(clienteDTO.telefone());
        cliente.setDataNascimento(java.time.LocalDate.parse(clienteDTO.dataNascimento()));
        cliente.setStatus(clienteDTO.status());
        // Data de cadastro é definida automaticamente

        if (clienteDTO.enderecos() != null) {
            cliente.getEnderecos().clear();
            cliente.getEnderecos().addAll(clienteDTO.enderecos());
            for (var endereco : cliente.getEnderecos()) {
                endereco.setCliente(cliente); // Vincula o endereço ao cliente
            }
        }
        return cliente;
    }

}
