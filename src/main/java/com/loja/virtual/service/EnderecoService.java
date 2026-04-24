package com.loja.virtual.service;

import com.loja.virtual.dto.EnderecoDTO;
import com.loja.virtual.mapper.EnderecoMapper;
import com.loja.virtual.model.Cliente;
import com.loja.virtual.model.Endereco;
import com.loja.virtual.repository.ClienteRepository;
import com.loja.virtual.repository.EnderecoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnderecoService {

    private final EnderecoRepository enderecoRepository;
    private final ClienteRepository clienteRepository;

    public Page<EnderecoDTO> buscarTodos(Pageable pageable) {
        Page<Endereco> page = enderecoRepository.findAll(pageable);
        if (page.isEmpty()) {
            throw new EntityNotFoundException("Nenhum endereço encontrado.");
        }
        return page.map(EnderecoMapper::toDTO);
    }

    public EnderecoDTO buscarPorId(long id) {
        Endereco endereco = enderecoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Endereço não encontrado com o ID: " + id));
        return EnderecoMapper.toDTO(endereco);
    }

    @Transactional
    public EnderecoDTO criarEndereco(EnderecoDTO enderecoDTO) {
        Cliente cliente = clienteRepository.findById(enderecoDTO.clienteId())
                .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado com o ID: " + enderecoDTO.clienteId()));
        Endereco endereco = EnderecoMapper.toEntity(enderecoDTO, cliente);
        enderecoRepository.save(endereco);
        return EnderecoMapper.toDTO(endereco);
    }

    @Transactional
    public EnderecoDTO atualizarEndereco(long id, EnderecoDTO enderecoDTO) {
        Endereco endereco = enderecoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Endereço não encontrado com o ID: " + id));
        Cliente cliente = clienteRepository.findById(enderecoDTO.clienteId())
                .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado com o ID: " + enderecoDTO.clienteId()));

        EnderecoMapper.updateEntity(endereco, enderecoDTO);
        enderecoRepository.save(endereco);
        return EnderecoMapper.toDTO(endereco);
    }

    @Transactional
    public void excluirEndereco(long id) {
        if (!enderecoRepository.existsById(id)) {
            throw new EntityNotFoundException("Endereço não encontrado com o ID: " + id);
        }
        enderecoRepository.deleteById(id);
    }
}
