package com.loja.virtual.controller;

import com.loja.virtual.dto.FamiliaView;
import com.loja.virtual.dto.Pagina;
import com.loja.virtual.dto.ProdutoView;
import com.loja.virtual.model.Modalidade;
import com.loja.virtual.service.CatalogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Catálogo público")
public class CatalogoController {
  private final CatalogoService service;

  @GetMapping("/produtos")
  @Operation(summary = "Listar produtos")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<Pagina<ProdutoView>> produtos(
      @RequestParam(required = false) String busca,
      @RequestParam(required = false) Long familiaId,
      @RequestParam(required = false) Modalidade modalidade,
      @RequestParam(defaultValue = "false") boolean disponivel,
      @ParameterObject @PageableDefault(sort = "nome") Pageable p) {
    return ResponseEntity.ok(service.produtos(busca, familiaId, modalidade, disponivel, p));
  }

  @GetMapping("/produtos/{slug}")
  @Operation(summary = "Consultar produto por slug")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<ProdutoView> produto(@PathVariable String slug) {
    return ResponseEntity.ok(service.produto(slug));
  }

  @GetMapping("/familias")
  @Operation(summary = "Listar categorias")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<List<FamiliaView>> familias() {
    return ResponseEntity.ok(service.familias(false));
  }
}
