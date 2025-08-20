package com.loja.virtual.service;

import com.loja.virtual.dto.EnderecoDTO;
import com.loja.virtual.model.Endereco;
import com.loja.virtual.repository.EnderecoRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EnderecoService {

    private final EnderecoRepository enderecoRepository;

    public List<Endereco> buscarTodos() {
        return enderecoRepository.findAll();
    }

    public Optional<Endereco> buscarPorId(long id) {
        return enderecoRepository.findById(id);
    }

    @Transactional
    public EnderecoDTO criarEndereco(EnderecoDTO enderecoDTO) {
        Endereco endereco = toEntity(enderecoDTO);
        enderecoRepository.save(endereco);
        return toDTO(endereco);
    }

    @Transactional
    public String excluirEndereco(long id) {
        Optional<Endereco> endereco = enderecoRepository.findById(id);
        enderecoRepository.deleteById(id);
        return "Endereço excluído com sucesso!";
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
                endereco.getTipo(),
                endereco.getCliente().getId());
    }

    public Endereco toEntity(EnderecoDTO enderecoDTO) {
        Endereco endereco = new Endereco();
        endereco.setId(enderecoDTO.id());
        endereco.setLogradouro(enderecoDTO.logradouro());
        endereco.setNumero(enderecoDTO.numero());
        endereco.setComplemento(enderecoDTO.complemento());
        endereco.setBairro(enderecoDTO.bairro());
        endereco.setCidade(enderecoDTO.cidade());
        endereco.setEstado(enderecoDTO.estado());
        endereco.setCep(enderecoDTO.cep());
        return endereco;
    }

}
