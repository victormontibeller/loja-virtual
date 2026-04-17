package com.loja.virtual.mapper;

import com.loja.virtual.dto.FamiliaDTO;
import com.loja.virtual.model.Familia;

import java.util.List;

public final class FamiliaMapper {

    private FamiliaMapper() {}

    public static FamiliaDTO toDTO(Familia familia) {
        if (familia == null) return null;
        List<FamiliaDTO> filhos = familia.getFilhos().stream()
                .map(FamiliaMapper::toDTO)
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

    public static void updateEntity(Familia familia, FamiliaDTO dto) {
        familia.setCodigo(dto.codigo());
        familia.setDescricao(dto.descricao());
        familia.setStatus(dto.status());
    }

    public static Familia toEntity(FamiliaDTO dto) {
        if (dto == null) return null;
        Familia familia = new Familia();
        updateEntity(familia, dto);
        return familia;
    }
}
