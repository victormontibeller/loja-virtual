package com.loja.virtual.controller;

import com.loja.virtual.dto.*;
import com.loja.virtual.service.RecuperacaoSenhaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação")
public class RecuperacaoSenhaController {
  private final RecuperacaoSenhaService service;

  @PostMapping("/recuperacao-senha")
  @Operation(summary = "Solicitar recuperação de senha por email")
  @ApiResponse(responseCode = "202", description = "Solicitação recebida; não comprova existência da conta ou entrega do email", useReturnTypeSchema = true)
  public ResponseEntity<RecuperacaoSenhaView> solicitar(
      @Valid @RequestBody RecuperacaoSenhaInput input, HttpServletRequest request) {
    service.solicitar(input, request.getRemoteAddr());
    return ResponseEntity.accepted().body(RecuperacaoSenhaView.aceita());
  }

  @PostMapping("/redefinicao-senha")
  @Operation(summary = "Redefinir senha e encerrar sessões anteriores")
  @ApiResponse(responseCode = "204", description = "Senha redefinida; autentique-se novamente")
  public ResponseEntity<Void> redefinir(
      @Valid @RequestBody RedefinicaoSenhaInput input, HttpServletRequest request) {
    service.redefinir(input, request.getRemoteAddr());
    return ResponseEntity.noContent().build();
  }
}
