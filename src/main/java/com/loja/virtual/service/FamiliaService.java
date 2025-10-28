package com.loja.virtual.service;

import com.loja.virtual.dto.FamiliaDTO;
import com.loja.virtual.model.Familia;
import com.loja.virtual.repository.FamiliaRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FamiliaService {

    private final FamiliaRepository familiaRepository;

    public List<FamiliaDTO> buscarTodos() {
        List<Familia> familias = familiaRepository.findAll();
        if (familias.isEmpty()) {
            throw new EntityNotFoundException("Nenhuma família encontrada.");
        }
        return familias.stream().map(this::toDTO).toList();
    }

    public FamiliaDTO buscarPorId(long id) {
        Familia familia = familiaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Família não encontrada com o ID: " + id));
        return toDTO(familia);
    }

    @Transactional
    public FamiliaDTO criarFamilia(FamiliaDTO familiaDTO) {
        if (familiaRepository.findByCodigo(familiaDTO.codigo()).isPresent()) {
            throw new EntityNotFoundException("Família já cadastrada: " + familiaDTO.codigo());
        }
        Familia familia = toEntity(familiaDTO);
        familiaRepository.save(familia);
        return toDTO(familia);
    }

    @Transactional
    public void excluirFamilia(long id) {
        Familia familia = familiaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Família não encontrada com o ID: " + id));
        familiaRepository.deleteById(id);
    }

    public FamiliaDTO toDTO(Familia familia) {
        List<FamiliaDTO> filhos = familia.getFilhos().stream()
                .map(this::toDTO)
                .toList();

        return new FamiliaDTO(
                familia.getId(),
                familia.getCodigo(),
                familia.getDescricao(),
                familia.getDataCadastro(),
                familia.getStatus(),
                familia.getPai() != null ? familia.getPai().getId() : null,
                filhos);
    }

    public Familia toEntity(FamiliaDTO familiaDTO) {
        Familia familia;
        if (familiaDTO.id() != null) {
            familia = familiaRepository.findById(familiaDTO.id()).orElseThrow(
                    () -> new EntityNotFoundException("Família não encontrada com o ID: " + familiaDTO.id()));
        } else {
            familia = new Familia();
        }
        familia.setCodigo(familiaDTO.codigo());
        familia.setDescricao(familiaDTO.descricao());
        familia.setStatus(familiaDTO.status());

        // Reconstroi familias
        familia.getFilhos().clear();
        if (familiaDTO.filhos() != null) {
            for (FamiliaDTO filhoDTO : familiaDTO.filhos()) {
                Familia filho = toEntity(filhoDTO);
                filho.setPai(familia);
                familia.getFilhos().add(filho);
            }
        }

        // Lógica para definir o pai e filhos pode ser adicionada aqui
        return familia;
    }
}
