package com.loja.virtual.service;

import com.loja.virtual.dto.EnderecoDTO;
import com.loja.virtual.model.Cliente;
import com.loja.virtual.model.Endereco;
import com.loja.virtual.repository.ClienteRepository;
import com.loja.virtual.repository.EnderecoRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EnderecoService {

    private final EnderecoRepository enderecoRepository;
    private final ClienteRepository clienteRepository;

    public List<EnderecoDTO> buscarTodos() {
        List<Endereco> enderecos = enderecoRepository.findAll();
        if (enderecos.isEmpty()) {
            throw new EntityNotFoundException("Nenhum endereço encontrado.");
        }
        return enderecos.stream().map(this::toDTO).toList();
    }

    public EnderecoDTO buscarPorId(long id) {
        Endereco endereco = enderecoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Endereço não encontrado com o ID: " + id));
        return toDTO(endereco);
    }

    @Transactional
    public EnderecoDTO criarEndereco(EnderecoDTO enderecoDTO) {
        Endereco endereco = toEntity(enderecoDTO);
        enderecoRepository.save(endereco);
        return toDTO(endereco);
    }

    @Transactional
    public void excluirEndereco(long id) {
        Endereco endereco = enderecoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Endereço não encontrado com o ID: " + id));
        enderecoRepository.deleteById(id);
    }

    public EnderecoDTO toDTO(Endereco endereco) {
        return new EnderecoDTO(
                endereco.getId(),
                endereco.getLogradouro(),
                endereco.getNumero(),
                endereco.getComplemento(),
                endereco.getBairro(),
                endereco.getCidade(),
                endereco.getEstado(),
                endereco.getCep(),
                endereco.getDataCadastro(),
                endereco.getStatus(),
                endereco.getTipo(),
                endereco.getCliente() != null ? endereco.getCliente().getId() : null);
    }

    public Endereco toEntity(EnderecoDTO enderecoDTO) {
        Endereco endereco;
        if (enderecoDTO.id() != null) {
            endereco = enderecoRepository.findById(enderecoDTO.id()).orElseThrow(
                    () -> new EntityNotFoundException("Endereço não encontrado com o ID: " + enderecoDTO.id()));
        } else {
            endereco = new Endereco();
        }
        endereco.setLogradouro(enderecoDTO.logradouro());
        endereco.setNumero(enderecoDTO.numero());
        endereco.setComplemento(enderecoDTO.complemento());
        endereco.setBairro(enderecoDTO.bairro());
        endereco.setCidade(enderecoDTO.cidade());
        endereco.setEstado(enderecoDTO.estado());
        endereco.setCep(enderecoDTO.cep());
        endereco.setTipo(enderecoDTO.tipo());
        endereco.setStatus(enderecoDTO.status());

        if (enderecoDTO.clienteId() != null) {
            Cliente cliente = clienteRepository.findById(enderecoDTO.clienteId())
                    .orElseThrow(() -> new EntityNotFoundException("Cliente não encontrado com o ID: " + enderecoDTO.clienteId()));
            endereco.setCliente(cliente);
        } else {
            endereco.setCliente(null);
        }
        return endereco;
    }

}
