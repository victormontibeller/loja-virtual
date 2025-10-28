package com.loja.virtual.service;

import com.loja.virtual.dto.ProdutoDTO;
import com.loja.virtual.model.Familia;
import com.loja.virtual.model.Produto;
import com.loja.virtual.repository.FamiliaRepository;
import com.loja.virtual.repository.ProdutoRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final FamiliaRepository familiaRepository;

    public List<ProdutoDTO> buscarTodos() {
        List<Produto> produtos = produtoRepository.findAll();
        if (produtos.isEmpty()) {
            throw new EntityNotFoundException("Nenhum produto encontrado.");
        }
        return produtos.stream().map(this::toDTO).toList();
    }

    public ProdutoDTO buscarPorId(long id) {
        Produto produto = produtoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Produto não encontrado com o ID: " + id));
        return toDTO(produto);
    }

    @Transactional
    public ProdutoDTO criarProduto(ProdutoDTO produtoDTO) {
        if (produtoRepository.findByCodigo(produtoDTO.codigo()).isPresent() ) {
            throw new EntityNotFoundException("Produto já cadastrado: " + produtoDTO.codigo());
        }
        Produto produto = toEntity(produtoDTO);
        produtoRepository.save(produto);
        return toDTO(produto);
    }

    @Transactional
    public void excluirProduto(long id) {
        Produto produto = produtoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Produto não encontrado com o ID: " + id));
        produtoRepository.deleteById(id);
    }

    public ProdutoDTO toDTO(Produto produto) {
         return new ProdutoDTO(
                produto.getId(),
                produto.getCodigo(),
                produto.getDescricao(),
                produto.getPreco(),
                produto.getDataCadastro(),
                produto.getStatus(),
                produto.getFamilia() != null ? produto.getFamilia().getId() : null);
    }

    public Produto toEntity(ProdutoDTO produtoDTO) {
        Produto produto;
        if (produtoDTO.id() != null) {
            produto = produtoRepository.findById(produtoDTO.id()).orElseThrow(
                    () -> new EntityNotFoundException("Produto não encontrado com o ID: " + produtoDTO.id()));
        } else {
            produto = new Produto();
        }
        produto.setCodigo(produtoDTO.codigo());
        produto.setDescricao(produtoDTO.descricao());
        produto.setPreco(produtoDTO.preco());
        produto.setStatus(produtoDTO.status());

        if (produtoDTO.familiaId() != null) {
            Familia familia = familiaRepository.findById(produtoDTO.familiaId())
                    .orElseThrow(() -> new EntityNotFoundException("Família de Produto não encontrada com o ID: " + produtoDTO.familiaId()));
            produto.setFamilia(familia);
        } else {
            produto.setFamilia(null);
        }
        return produto;
    }
}
