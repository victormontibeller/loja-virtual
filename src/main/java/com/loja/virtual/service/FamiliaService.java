package com.loja.virtual.service;

import com.loja.virtual.dto.FamiliaDTO;
import com.loja.virtual.exception.EntityDuplicatedException;
import com.loja.virtual.mapper.FamiliaMapper;
import com.loja.virtual.model.Familia;
import com.loja.virtual.repository.FamiliaRepository;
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
public class FamiliaService {

    private final FamiliaRepository familiaRepository;

    public Page<FamiliaDTO> buscarTodos(Pageable pageable) {
        Page<Familia> page = familiaRepository.findAll(pageable);
        if (page.isEmpty()) {
            throw new EntityNotFoundException("Nenhuma família encontrada.");
        }
        return page.map(FamiliaMapper::toDTO);
    }

    public FamiliaDTO buscarPorId(long id) {
        Familia familia = familiaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Família não encontrada com o ID: " + id));
        return FamiliaMapper.toDTO(familia);
    }

    @Transactional
    public FamiliaDTO criarFamilia(FamiliaDTO familiaDTO) {
        if (familiaRepository.findByCodigo(familiaDTO.codigo()).isPresent()) {
            throw new EntityDuplicatedException("Família já cadastrada com o código: " + familiaDTO.codigo());
        }
        Familia familia = FamiliaMapper.toEntity(familiaDTO);

        if (familiaDTO.paiId() != null) {
            Familia pai = familiaRepository.findById(familiaDTO.paiId())
                    .orElseThrow(() -> new EntityNotFoundException("Família pai não encontrada com o ID: " + familiaDTO.paiId()));
            familia.setPai(pai);
        }

        if (familiaDTO.filhos() != null) {
            for (FamiliaDTO filhoDTO : familiaDTO.filhos()) {
                Familia filho = FamiliaMapper.toEntity(filhoDTO);
                filho.setPai(familia);
                familia.getFilhos().add(filho);
            }
        }

        familiaRepository.save(familia);
        return FamiliaMapper.toDTO(familia);
    }

    @Transactional
    public FamiliaDTO atualizarFamilia(long id, FamiliaDTO familiaDTO) {
        Familia familia = familiaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Família não encontrada com o ID: " + id));

        familiaRepository.findByCodigo(familiaDTO.codigo())
                .filter(f -> !f.getId().equals(id))
                .ifPresent(f -> { throw new EntityDuplicatedException("Família já cadastrada com o código: " + familiaDTO.codigo()); });

        FamiliaMapper.updateEntity(familia, familiaDTO);

        if (familiaDTO.paiId() != null) {
            Familia pai = familiaRepository.findById(familiaDTO.paiId())
                    .orElseThrow(() -> new EntityNotFoundException("Família pai não encontrada com o ID: " + familiaDTO.paiId()));
            familia.setPai(pai);
        } else {
            familia.setPai(null);
        }

        familiaRepository.save(familia);
        return FamiliaMapper.toDTO(familia);
    }

    @Transactional
    public void excluirFamilia(long id) {
        if (!familiaRepository.existsById(id)) {
            throw new EntityNotFoundException("Família não encontrada com o ID: " + id);
        }
        familiaRepository.deleteById(id);
    }
}
