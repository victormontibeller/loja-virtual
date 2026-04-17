package com.loja.virtual.controller;

import com.loja.virtual.dto.FamiliaDTO;
import com.loja.virtual.service.FamiliaService;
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

@RestController
@RequestMapping("/familias")
@RequiredArgsConstructor
@Tag(name = "Famílias", description = "Operações de cadastro e manutenção de famílias de produtos")
public class FamiliaController {

    private final FamiliaService familiaService;

    @PostMapping
    @Operation(summary = "Cadastrar família", description = "Cria uma nova família de produtos")
    public ResponseEntity<FamiliaDTO> cadastrarFamilia(@Valid @RequestBody FamiliaDTO familiaDTO) {
        FamiliaDTO familia = familiaService.criarFamilia(familiaDTO);
        URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(familia.id()).toUri();
        return ResponseEntity.created(uri).body(familia);
    }

    @GetMapping
    @Operation(summary = "Listar famílias", description = "Retorna famílias paginadas")
    public ResponseEntity<Page<FamiliaDTO>> listarFamilias(
            @PageableDefault(size = 20, sort = "descricao") Pageable pageable) {
        return ResponseEntity.ok(familiaService.buscarTodos(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar família por ID", description = "Retorna uma família específica")
    public ResponseEntity<FamiliaDTO> buscarFamiliaPorId(@PathVariable long id) {
        return ResponseEntity.ok(familiaService.buscarPorId(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar família", description = "Atualiza os dados de uma família existente")
    public ResponseEntity<FamiliaDTO> atualizarFamilia(@PathVariable long id, @Valid @RequestBody FamiliaDTO familiaDTO) {
        return ResponseEntity.ok(familiaService.atualizarFamilia(id, familiaDTO));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir família", description = "Remove uma família pelo identificador")
    public ResponseEntity<Void> excluirFamilia(@PathVariable long id) {
        familiaService.excluirFamilia(id);
        return ResponseEntity.noContent().build();
    }
}
