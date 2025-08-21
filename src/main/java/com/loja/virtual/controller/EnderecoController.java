package com.loja.virtual.controller;

import com.loja.virtual.dto.EnderecoDTO;
import com.loja.virtual.service.EnderecoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/enderecos")
@RequiredArgsConstructor
public class EnderecoController {

    private final EnderecoService enderecoService;

    @PostMapping
    public ResponseEntity<EnderecoDTO> cadastrarEndereco(@Valid @RequestBody EnderecoDTO EnderecoDTO){
        EnderecoDTO endereco = enderecoService.criarEndereco(EnderecoDTO);
        return ResponseEntity.ok(endereco);
    }

    @GetMapping
    public ResponseEntity<List<EnderecoDTO>> listarEnderecos(){
        List<EnderecoDTO> enderecos = enderecoService.buscarTodos();
        return ResponseEntity.ok(enderecos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EnderecoDTO> buscarEnderecoPorId(@PathVariable long id){
        EnderecoDTO enderecos = enderecoService.buscarPorId(id);
        return ResponseEntity.ok(enderecos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluirEndereco(@PathVariable long id) {
        enderecoService.excluirEndereco(id);
        return ResponseEntity.noContent().build();
    }
}
