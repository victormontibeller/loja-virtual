package com.loja.virtual.controller;

import com.loja.virtual.dto.EstoqueInput;
import com.loja.virtual.dto.FamiliaInput;
import com.loja.virtual.dto.FamiliaView;
import com.loja.virtual.dto.FilaPedido;
import com.loja.virtual.dto.Pagina;
import com.loja.virtual.dto.PedidoView;
import com.loja.virtual.dto.ProdutoInput;
import com.loja.virtual.dto.ProdutoView;
import com.loja.virtual.dto.SkuView;
import com.loja.virtual.service.CatalogoService;
import com.loja.virtual.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@Tag(name = "Administração do catálogo")
public class AdminCatalogoController {
  private final CatalogoService service;
  private final PedidoService pedidos;

  @GetMapping("/produtos/{id}")
  @Operation(summary = "Consultar produto administrativo")
  @ApiResponse(responseCode = "200", description = "Produto")
  public ResponseEntity<ProdutoView> produto(@PathVariable Long id) {
    return ResponseEntity.ok(service.produtoAdmin(id));
  }

  @GetMapping("/familias/{id}")
  @Operation(summary = "Consultar categoria administrativa")
  @ApiResponse(responseCode = "200", description = "Categoria")
  public ResponseEntity<FamiliaView> categoria(@PathVariable Long id) {
    return ResponseEntity.ok(service.familiaAdmin(id));
  }

  @GetMapping("/producao")
  @Operation(summary = "Consultar fila de produção paga")
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  public ResponseEntity<Pagina<PedidoView>> fila(@ParameterObject @PageableDefault Pageable p) {
    return ResponseEntity.ok(pedidos.fila(FilaPedido.PRODUCAO, p));
  }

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
      @ParameterObject @PageableDefault(sort = "id") Pageable p) {
    return ResponseEntity.ok(service.produtosAdmin(busca, familiaId, p));
  }

  @PostMapping("/produtos")
  @Operation(summary = "Criar recurso")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<ProdutoView> criar(@Valid @RequestBody ProdutoInput d) {
    var v = service.salvar(null, d);
    return ResponseEntity.created(URI.create("/api/admin/produtos/" + v.id())).body(v);
  }

  @PutMapping("/produtos/{id}")
  @Operation(summary = "Editar recurso")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<ProdutoView> editar(
      @PathVariable Long id, @Valid @RequestBody ProdutoInput d) {
    return ResponseEntity.ok(service.salvar(id, d));
  }

  @PutMapping("/skus/{id}/estoque")
  @Operation(summary = "Atualizar saldo físico")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<SkuView> estoque(
      @PathVariable Long id, @Valid @RequestBody EstoqueInput d) {
    return ResponseEntity.ok(service.estoque(id, d));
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
    return ResponseEntity.ok(service.familias(true));
  }

  @PostMapping("/familias")
  @Operation(summary = "Salvar categoria")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<FamiliaView> familia(@Valid @RequestBody FamiliaInput d) {
    var familia = service.familia(null, d);
    return ResponseEntity.created(URI.create("/api/admin/familias/" + familia.id())).body(familia);
  }

  @PutMapping("/familias/{id}")
  @Operation(summary = "Salvar categoria")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<FamiliaView> familia(
      @PathVariable Long id, @Valid @RequestBody FamiliaInput d) {
    return ResponseEntity.ok(service.familia(id, d));
  }
}
