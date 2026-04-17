package com.loja.virtual.mapper;

import com.loja.virtual.dto.ProdutoDTO;
import com.loja.virtual.model.Familia;
import com.loja.virtual.model.Produto;

public final class ProdutoMapper {

    private ProdutoMapper() {}

    public static ProdutoDTO toDTO(Produto produto) {
        if (produto == null) return null;
        return new ProdutoDTO(
                produto.getId(),
                produto.getCodigo(),
                produto.getDescricao(),
                produto.getPreco(),
                produto.getDataCadastro(),
                produto.getStatus(),
                produto.getFamilia() != null ? produto.getFamilia().getId() : null);
    }

    public static void updateEntity(Produto produto, ProdutoDTO dto, Familia familia) {
        produto.setCodigo(dto.codigo());
        produto.setDescricao(dto.descricao());
        produto.setPreco(dto.preco());
        produto.setStatus(dto.status());
        produto.setFamilia(familia);
    }

    public static Produto toEntity(ProdutoDTO dto, Familia familia) {
        if (dto == null) return null;
        Produto produto = new Produto();
        updateEntity(produto, dto, familia);
        return produto;
    }
}
