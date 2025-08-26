package com.loja.virtual.service;

import com.loja.virtual.dto.ClienteDTO;
import com.loja.virtual.dto.EnderecoDTO;
import com.loja.virtual.mapper.EnderecoMapper;
import com.loja.virtual.model.Cliente;
import com.loja.virtual.model.Endereco;
import com.loja.virtual.repository.ClienteRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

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
        List<EnderecoDTO> enderecos = cliente.getEnderecos().stream()
                .map(EnderecoMapper::toDTO)
                .toList();

        return new ClienteDTO(
                cliente.getId(),
                cliente.getNome(),
                cliente.getCpfcnpj(),
                cliente.getEmail(),
                cliente.getTelefone(),
                cliente.getDataNascimento().toString(), // Formato: "dd/MM/yyyy"
                cliente.getStatus(),
                cliente.getDataCadastro().toString(), // Formato: "dd/MM/yyyy"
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
        cliente.setCpfcnpj(clienteDTO.cpfCnpj());
        cliente.setEmail(clienteDTO.email());
        cliente.setTelefone(clienteDTO.telefone());
        cliente.setDataNascimento(parseDate(clienteDTO.dataNascimento(), "dataNascimento"));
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

    private LocalDate parseDate(String value, String field) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value, DATE_FMT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Campo '" + field + "' inválido. Formato esperado: dd/MM/yyyy. Valor recebido: " + value);
        }
    }
}
