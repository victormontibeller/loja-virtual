package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ProdutoInput(
    @PositiveOrZero(message = "A versão do produto deve ser maior ou igual a zero.")
        @Schema(
            description =
                "Versão retornada no GET administrativo; obrigatória na edição e omitida na"
                    + " criação. Uma versão obsoleta retorna 409 EDICAO_DESATUALIZADA.")
        Long versao,
    @NotBlank(message = "O código do produto é obrigatório.")
        @Size(max = 100, message = "O código do produto deve ter no máximo 100 caracteres.")
        String codigo,
    @NotBlank(message = "O slug é obrigatório.")
        @Pattern(
            regexp = "[a-z0-9]+(?:-[a-z0-9]+)*",
            message =
                "O slug deve conter letras minúsculas e números, separados por hífens simples.")
        @Size(max = 150, message = "O slug deve ter no máximo 150 caracteres.")
        String slug,
    @NotBlank(message = "O nome do produto é obrigatório.")
        @Size(max = 150, message = "O nome do produto deve ter no máximo 150 caracteres.")
        String nome,
    @NotBlank(message = "A descrição do produto é obrigatória.")
        @Size(max = 4000, message = "A descrição do produto deve ter no máximo 4000 caracteres.")
        String descricao,
    @Size(max = 255, message = "Os cuidados devem ter no máximo 255 caracteres.") String cuidados,
    @Size(max = 255, message = "O acabamento deve ter no máximo 255 caracteres.") String acabamento,
    @NotNull(message = "A família é obrigatória.")
        @Positive(message = "O ID da família deve ser maior que zero.")
        Long familiaId,
    boolean ativo,
    @NotNull(message = "A lista de imagens é obrigatória.")
        @Size(max = 8, message = "Informe no máximo 8 imagens.")
        List<
                @NotNull(message = "A imagem não pode ser nula.")
                @Pattern(
                    regexp = "/api/media/[a-f0-9-]+\\.png",
                    message = "A imagem deve usar uma URL PNG do catálogo em /api/media/.")
                String>
            imagens,
    @NotEmpty(message = "Informe ao menos um SKU.")
        @Size(max = 30, message = "Informe no máximo 30 SKUs.")
        List<@NotNull(message = "O SKU não pode ser nulo.") @Valid SkuInput> skus) {}
