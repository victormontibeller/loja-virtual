package com.loja.virtual.controller;

import com.loja.virtual.dto.ExpedicaoInput;
import com.loja.virtual.dto.FilaPedido;
import com.loja.virtual.dto.Pagina;
import com.loja.virtual.dto.PedidoView;
import com.loja.virtual.dto.ResumoPedidosView;
import com.loja.virtual.service.PagamentoService;
import com.loja.virtual.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/admin/pedidos")
@RequiredArgsConstructor
@Tag(name = "Administração de pedidos")
public class AdminPedidoController {
  private final PedidoService pedidos;
  private final PagamentoService pagamentos;

  @GetMapping
  @Operation(summary = "Listar pedidos")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<Pagina<PedidoView>> listar(
      @RequestParam(required = false) FilaPedido fila, @ParameterObject @PageableDefault Pageable p) {
    return ResponseEntity.ok(fila == null ? pedidos.listar(p, true) : pedidos.fila(fila, p));
  }

  @GetMapping("/resumo")
  @Operation(summary = "Contar pedidos nas filas de produção, expedição e análise")
  public ResumoPedidosView resumo() {
    return pedidos.resumo();
  }

  @GetMapping("/{id}")
  @Operation(summary = "Consultar pedido")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<PedidoView> obter(@PathVariable Long id) {
    return ResponseEntity.ok(pedidos.obter(id, true));
  }

  @PostMapping("/{id}/producao/iniciar")
  @Operation(summary = "Iniciar produção")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<PedidoView> iniciar(@PathVariable Long id) {
    return ResponseEntity.ok(pedidos.produzir(id, false));
  }

  @PostMapping("/{id}/producao/concluir")
  @Operation(summary = "Concluir produção")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<PedidoView> concluir(@PathVariable Long id) {
    return ResponseEntity.ok(pedidos.produzir(id, true));
  }

  @PostMapping("/{id}/expedicao")
  @Operation(summary = "Registrar expedição")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<PedidoView> expedir(
      @PathVariable Long id, @Valid @RequestBody ExpedicaoInput d) {
    return ResponseEntity.ok(pedidos.expedir(id, d));
  }

  @PostMapping("/{id}/entrega")
  @Operation(summary = "Confirmar entrega")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<PedidoView> entregar(@PathVariable Long id) {
    return ResponseEntity.ok(pedidos.entregar(id));
  }

  @PostMapping("/{id}/reembolso")
  @Operation(summary = "Solicitar reembolso integral")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<PedidoView> reembolsar(@PathVariable Long id) {
    return ResponseEntity.ok(pagamentos.reembolsar(id));
  }
}
