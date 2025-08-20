package com.loja.virtual.controller;

import com.loja.virtual.dto.EnderecoDTO;
import com.loja.virtual.model.Endereco;
import com.loja.virtual.service.EnderecoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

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
    public ResponseEntity<List<Endereco>> listarEnderecos(){
        List<Endereco> enderecos = enderecoService.buscarTodos();
        return ResponseEntity.ok(enderecos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Optional<Endereco>> buscarEnderecoPorId(@PathVariable long id){
        return ResponseEntity.ok().body(enderecoService.buscarPorId(id));
    }
}
