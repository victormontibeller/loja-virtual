package com.loja.virtual.controller;

import com.loja.virtual.dto.EnderecoDTO;
import com.loja.virtual.service.EnderecoService;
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
@RequestMapping("/enderecos")
@RequiredArgsConstructor
@Tag(name = "Endereços", description = "Operações de cadastro e manutenção de endereços")
public class EnderecoController {

    private final EnderecoService enderecoService;

    @PostMapping
    @Operation(summary = "Cadastrar endereço", description = "Cria um novo endereço para um cliente")
    public ResponseEntity<EnderecoDTO> cadastrarEndereco(@Valid @RequestBody EnderecoDTO enderecoDTO) {
        EnderecoDTO endereco = enderecoService.criarEndereco(enderecoDTO);
        URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(endereco.id()).toUri();
        return ResponseEntity.created(uri).body(endereco);
    }

    @GetMapping
    @Operation(summary = "Listar endereços", description = "Retorna endereços paginados")
    public ResponseEntity<Page<EnderecoDTO>> listarEnderecos(
            @PageableDefault(size = 20, sort = "logradouro") Pageable pageable) {
        return ResponseEntity.ok(enderecoService.buscarTodos(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar endereço por ID", description = "Retorna um endereço específico")
    public ResponseEntity<EnderecoDTO> buscarEnderecoPorId(@PathVariable long id) {
        return ResponseEntity.ok(enderecoService.buscarPorId(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar endereço", description = "Atualiza os dados de um endereço existente")
    public ResponseEntity<EnderecoDTO> atualizarEndereco(@PathVariable long id, @Valid @RequestBody EnderecoDTO enderecoDTO) {
        return ResponseEntity.ok(enderecoService.atualizarEndereco(id, enderecoDTO));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir endereço", description = "Remove um endereço pelo identificador")
    public ResponseEntity<Void> excluirEndereco(@PathVariable long id) {
        enderecoService.excluirEndereco(id);
        return ResponseEntity.noContent().build();
    }
}
