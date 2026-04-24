package com.loja.virtual.service;

import com.loja.virtual.dto.ProdutoDTO;
import com.loja.virtual.exception.EntityDuplicatedException;
import com.loja.virtual.mapper.ProdutoMapper;
import com.loja.virtual.model.Familia;
import com.loja.virtual.model.Produto;
import com.loja.virtual.repository.FamiliaRepository;
import com.loja.virtual.repository.ProdutoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final FamiliaRepository familiaRepository;

    public Page<ProdutoDTO> buscarTodos(Pageable pageable) {
        Page<Produto> page = produtoRepository.findAll(pageable);
        if (page.isEmpty()) {
            throw new EntityNotFoundException("Nenhum produto encontrado.");
        }
        return page.map(ProdutoMapper::toDTO);
    }

    public ProdutoDTO buscarPorId(long id) {
        Produto produto = produtoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Produto não encontrado com o ID: " + id));
        return ProdutoMapper.toDTO(produto);
    }

    @Transactional
    public ProdutoDTO criarProduto(ProdutoDTO produtoDTO) {
        if (produtoRepository.findByCodigo(produtoDTO.codigo()).isPresent()) {
            throw new EntityDuplicatedException("Produto já cadastrado com o código: " + produtoDTO.codigo());
        }
        Familia familia = familiaRepository.findById(produtoDTO.familiaId())
                .orElseThrow(() -> new EntityNotFoundException("Família não encontrada com o ID: " + produtoDTO.familiaId()));
        Produto produto = ProdutoMapper.toEntity(produtoDTO, familia);
        produtoRepository.save(produto);
        return ProdutoMapper.toDTO(produto);
    }

    @Transactional
    public ProdutoDTO atualizarProduto(long id, ProdutoDTO produtoDTO) {
        Produto produto = produtoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Produto não encontrado com o ID: " + id));
        produtoRepository.findByCodigo(produtoDTO.codigo())
                .filter(p -> !p.getId().equals(id))
                .ifPresent(p -> { throw new EntityDuplicatedException("Produto já cadastrado com o código: " + produtoDTO.codigo()); });
        Familia familia = familiaRepository.findById(produtoDTO.familiaId())
                .orElseThrow(() -> new EntityNotFoundException("Família não encontrada com o ID: " + produtoDTO.familiaId()));
        ProdutoMapper.updateEntity(produto, produtoDTO, familia);
        produtoRepository.save(produto);
        return ProdutoMapper.toDTO(produto);
    }

    @Transactional
    public void excluirProduto(long id) {
        if (!produtoRepository.existsById(id)) {
            throw new EntityNotFoundException("Produto não encontrado com o ID: " + id);
        }
        produtoRepository.deleteById(id);
    }
}
