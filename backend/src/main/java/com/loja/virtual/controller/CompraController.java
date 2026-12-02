package com.loja.virtual.controller;

import com.loja.virtual.dto.CheckoutInput;
import com.loja.virtual.dto.CotacaoInput;
import com.loja.virtual.dto.CotacaoView;
import com.loja.virtual.dto.EstimativaFreteInput;
import com.loja.virtual.dto.EstimativaFreteView;
import com.loja.virtual.dto.IntegracoesView;
import com.loja.virtual.dto.Pagina;
import com.loja.virtual.dto.PedidoView;
import com.loja.virtual.gateway.FreteGateway;
import com.loja.virtual.gateway.PagamentoGateway;
import com.loja.virtual.service.CheckoutService;
import com.loja.virtual.service.CotacaoService;
import com.loja.virtual.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Compras")
public class CompraController {
  @Value("${loja.ambiente-teste:false}")
  private boolean ambienteTeste;

  private final CotacaoService cotacoes;
  private final CheckoutService checkouts;
  private final PedidoService pedidos;
  private final PagamentoGateway pagamento;
  private final FreteGateway frete;

  @GetMapping("/integracoes/status")
  @Operation(summary = "Consultar disponibilidade das integrações")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<IntegracoesView> status() {
    return ResponseEntity.ok(
        new IntegracoesView(pagamento.configurado(), frete.configurado(), ambienteTeste));
  }

  @PostMapping("/fretes/estimativas")
  @Operation(summary = "Estimar o frete de uma variação para um CEP, sem reservar a peça")
  @ApiResponse(responseCode = "200", description = "Estimativas para a quantidade solicitada",
      useReturnTypeSchema = true)
  public ResponseEntity<List<EstimativaFreteView>> estimar(
      @Valid @RequestBody EstimativaFreteInput d, HttpServletRequest request) {
    return ResponseEntity.ok(cotacoes.estimar(d, request.getRemoteAddr()));
  }

  @SecurityRequirement(name = "bearerAuth")
  @PostMapping("/fretes/cotacoes")
  @Operation(summary = "Cotar frete")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<List<CotacaoView>> cotar(@Valid @RequestBody CotacaoInput d) {
    return ResponseEntity.ok(cotacoes.cotar(d));
  }

  @SecurityRequirement(name = "bearerAuth")
  @PostMapping("/checkouts")
  @Operation(summary = "Criar ou recuperar checkout idempotente")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<PedidoView> checkout(
      @RequestHeader("Idempotency-Key") String chave, @Valid @RequestBody CheckoutInput d) {
    var p = checkouts.criar(chave, d);
    return ResponseEntity.created(URI.create("/api/me/pedidos/" + p.id())).body(p);
  }

  @SecurityRequirement(name = "bearerAuth")
  @GetMapping("/me/pedidos")
  @Operation(summary = "Listar pedidos")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<Pagina<PedidoView>> listar(@ParameterObject @PageableDefault Pageable p) {
    return ResponseEntity.ok(pedidos.listar(p, false));
  }

  @SecurityRequirement(name = "bearerAuth")
  @GetMapping("/me/pedidos/{id}")
  @Operation(summary = "Consultar pedido")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<PedidoView> obter(@PathVariable Long id) {
    return ResponseEntity.ok(pedidos.obter(id, false));
  }

  @SecurityRequirement(name = "bearerAuth")
  @PostMapping("/me/pedidos/{id}/cancelamento")
  @Operation(summary = "Cancelar pedido ou solicitar cancelamento")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<PedidoView> cancelar(@PathVariable Long id) {
    return ResponseEntity.ok(pedidos.cancelar(id));
  }
}
