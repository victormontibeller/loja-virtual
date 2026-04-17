package com.loja.virtual.controller;

import com.loja.virtual.dto.PedidoDTO;
import com.loja.virtual.model.enums.StatusPedido;
import com.loja.virtual.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/pedidos")
@RequiredArgsConstructor
@Tag(name = "Pedidos", description = "Operações de criação, consulta e atualização de pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    @PostMapping
    @Operation(summary = "Criar pedido", description = "Cria um novo pedido com seus itens")
    public ResponseEntity<PedidoDTO> criarPedido(@Valid @RequestBody PedidoDTO pedidoDTO) {
        PedidoDTO pedido = pedidoService.criarPedido(pedidoDTO);
        URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(pedido.id()).toUri();
        return ResponseEntity.created(uri).body(pedido);
    }

    @GetMapping
    @Operation(summary = "Listar pedidos", description = "Retorna pedidos paginados")
    public ResponseEntity<Page<PedidoDTO>> listarPedidos(
            @PageableDefault(size = 20, sort = "dataPedido") Pageable pageable) {
        return ResponseEntity.ok(pedidoService.buscarTodos(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar pedido por ID", description = "Retorna um pedido específico")
    public ResponseEntity<PedidoDTO> buscarPedidoPorId(@PathVariable long id) {
        return ResponseEntity.ok(pedidoService.buscarPorId(id));
    }

    @GetMapping("/cliente/{clienteId}")
    @Operation(summary = "Buscar pedidos por cliente", description = "Retorna os pedidos de um cliente")
    public ResponseEntity<List<PedidoDTO>> buscarPedidosPorCliente(@PathVariable long clienteId) {
        return ResponseEntity.ok(pedidoService.buscarPorClienteId(clienteId));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Atualizar status do pedido", description = "Atualiza o status de um pedido")
    public ResponseEntity<PedidoDTO> atualizarStatus(@PathVariable long id, @RequestParam StatusPedido status) {
        return ResponseEntity.ok(pedidoService.atualizarStatus(id, status));
    }

    @PatchMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar pedido", description = "Cancela um pedido quando a regra de negócio permite")
    public ResponseEntity<PedidoDTO> cancelarPedido(@PathVariable long id) {
        return ResponseEntity.ok(pedidoService.cancelarPedido(id));
    }
}
