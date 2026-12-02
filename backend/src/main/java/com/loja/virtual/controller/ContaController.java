package com.loja.virtual.controller;

import com.loja.virtual.dto.DadosCompraInput;
import com.loja.virtual.dto.EnderecoInput;
import com.loja.virtual.dto.EnderecoView;
import com.loja.virtual.dto.PerfilInput;
import com.loja.virtual.dto.PerfilView;
import com.loja.virtual.service.ContaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/me")
@RequiredArgsConstructor
@Tag(name = "Minha conta")
public class ContaController {
  private final ContaService service;

  @GetMapping
  @Operation(summary = "Consultar perfil próprio")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<PerfilView> perfil() {
    return ResponseEntity.ok(service.perfil());
  }

  @PutMapping
  @Operation(summary = "Atualizar perfil próprio")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<PerfilView> atualizar(@Valid @RequestBody PerfilInput d) {
    return ResponseEntity.ok(service.atualizar(d));
  }

  @PutMapping("/dados-compra")
  @Operation(summary = "Atualizar CPF e telefone do comprador autenticado")
  public ResponseEntity<PerfilView> atualizarDadosCompra(@Valid @RequestBody DadosCompraInput d) {
    return ResponseEntity.ok(service.atualizarDadosCompra(d));
  }

  @GetMapping("/enderecos")
  @Operation(summary = "Listar endereços próprios")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<List<EnderecoView>> enderecos() {
    return ResponseEntity.ok(service.enderecos());
  }

  @PostMapping("/enderecos")
  @Operation(summary = "Criar recurso")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<EnderecoView> criar(@Valid @RequestBody EnderecoInput d) {
    var v = service.salvar(null, d);
    return ResponseEntity.created(URI.create("/api/me/enderecos/" + v.id())).body(v);
  }

  @GetMapping("/enderecos/{id}")
  @Operation(summary = "Consultar endereço próprio")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<EnderecoView> endereco(@PathVariable Long id) {
    return ResponseEntity.ok(com.loja.virtual.mapper.LojaMapper.endereco(service.endereco(id)));
  }

  @PutMapping("/enderecos/{id}")
  @Operation(summary = "Editar recurso")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<EnderecoView> editar(
      @PathVariable Long id, @Valid @RequestBody EnderecoInput d) {
    return ResponseEntity.ok(service.salvar(id, d));
  }

  @DeleteMapping("/enderecos/{id}")
  @Operation(summary = "Excluir endereço próprio")
  @ApiResponses({
    @ApiResponse(
        responseCode = "204",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<Void> excluir(@PathVariable Long id) {
    service.excluir(id);
    return ResponseEntity.noContent().build();
  }
}
