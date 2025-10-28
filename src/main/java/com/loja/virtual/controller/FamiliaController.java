package com.loja.virtual.controller;

import com.loja.virtual.dto.FamiliaDTO;
import com.loja.virtual.service.FamiliaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/familias")
@RequiredArgsConstructor
public class FamiliaController {

    private final FamiliaService familiaService;

    @PostMapping
    public ResponseEntity<FamiliaDTO> cadastrarFamilia(@Valid @RequestBody FamiliaDTO familiaDTO){
        FamiliaDTO familia = familiaService.criarFamilia(familiaDTO);
        return ResponseEntity.ok(familia);
    }

    @GetMapping
    public ResponseEntity<List<FamiliaDTO>> listarFamilias(){
        List<FamiliaDTO> familias = familiaService.buscarTodos();
        return ResponseEntity.ok(familias);
    }

    @GetMapping("/{id}")
    public ResponseEntity<FamiliaDTO> buscarFamiliaPorId(@PathVariable long id){
        FamiliaDTO familias = familiaService.buscarPorId(id);
        return ResponseEntity.ok(familias);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluirFamilia(@PathVariable long id) {
        familiaService.excluirFamilia(id);
        return ResponseEntity.noContent().build();
    }
}
