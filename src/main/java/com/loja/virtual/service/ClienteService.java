package com.loja.virtual.service;

import com.loja.virtual.dto.ClienteDTO;
import com.loja.virtual.exception.EntityDuplicatedException;
import com.loja.virtual.mapper.ClienteMapper;
import com.loja.virtual.model.Cliente;
import com.loja.virtual.repository.ClienteRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public Page<ClienteDTO> buscarTodos(Pageable pageable) {
        Page<Cliente> page = clienteRepository.findAll(pageable);
        if (page.isEmpty()) {
            throw new EntityNotFoundException("Nenhum cliente encontrado.");
        }
        return page.map(ClienteMapper::toDTO);
    }

    public ClienteDTO buscarPorId(long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado com o ID: " + id));
        return ClienteMapper.toDTO(cliente);
    }

    @Transactional
    public ClienteDTO criarCliente(ClienteDTO clienteDTO) {
        if (clienteRepository.findByCpfCnpj(clienteDTO.cpfCnpj()).isPresent()) {
            throw new EntityDuplicatedException("CPF já cadastrado: " + clienteDTO.cpfCnpj());
        }
        Cliente cliente = ClienteMapper.toEntity(clienteDTO);
        clienteRepository.save(cliente);
        return ClienteMapper.toDTO(cliente);
    }

    @Transactional
    public ClienteDTO atualizarCliente(long id, ClienteDTO clienteDTO) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado com o ID: " + id));

        clienteRepository.findByCpfCnpj(clienteDTO.cpfCnpj())
                .filter(c -> !c.getId().equals(id))
                .ifPresent(c -> { throw new EntityDuplicatedException("CPF já cadastrado: " + clienteDTO.cpfCnpj()); });

        ClienteMapper.updateEntity(cliente, clienteDTO);
        clienteRepository.save(cliente);
        return ClienteMapper.toDTO(cliente);
    }

    @Transactional
    public void excluirCliente(long id) {
        if (!clienteRepository.existsById(id)) {
            throw new EntityNotFoundException("Cliente não encontrado com o ID: " + id);
        }
        clienteRepository.deleteById(id);
    }
}
