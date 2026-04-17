package com.loja.virtual.controller;

import com.loja.virtual.dto.PagamentoDTO;
import com.loja.virtual.service.PagamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/pagamentos")
@RequiredArgsConstructor
@Tag(name = "Pagamentos", description = "Operações de registro, consulta e estorno de pagamentos")
public class PagamentoController {

    private final PagamentoService pagamentoService;

    @PostMapping
    @Operation(summary = "Registrar pagamento", description = "Registra o pagamento de um pedido")
    public ResponseEntity<PagamentoDTO> registrarPagamento(@Valid @RequestBody PagamentoDTO pagamentoDTO) {
        PagamentoDTO pagamento = pagamentoService.registrarPagamento(pagamentoDTO);
        URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(pagamento.id()).toUri();
        return ResponseEntity.created(uri).body(pagamento);
    }

    @GetMapping("/pedido/{pedidoId}")
    @Operation(summary = "Buscar pagamento por pedido", description = "Retorna o pagamento vinculado a um pedido")
    public ResponseEntity<PagamentoDTO> buscarPorPedido(@PathVariable long pedidoId) {
        return ResponseEntity.ok(pagamentoService.buscarPorPedidoId(pedidoId));
    }

    @PatchMapping("/pedido/{pedidoId}/estornar")
    @Operation(summary = "Estornar pagamento", description = "Realiza o estorno do pagamento de um pedido")
    public ResponseEntity<PagamentoDTO> estornarPagamento(@PathVariable long pedidoId) {
        return ResponseEntity.ok(pagamentoService.estornarPagamento(pedidoId));
    }
}
