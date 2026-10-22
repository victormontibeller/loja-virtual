package com.loja.virtual.controller;

import com.loja.virtual.dto.LoginDTO;
import com.loja.virtual.dto.RegisterDTO;
import com.loja.virtual.dto.TokenDTO;
import com.loja.virtual.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação")
public class AuthController {
  private final AuthService service;

  @PostMapping("/register")
  @Operation(summary = "Criar conta e cliente próprio")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<TokenDTO> register(@Valid @RequestBody RegisterDTO dto) {
    return ResponseEntity.created(URI.create("/api/me")).body(service.register(dto));
  }

  @PostMapping("/login")
  @Operation(summary = "Autenticar por email")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<TokenDTO> login(@Valid @RequestBody LoginDTO dto) {
    return ResponseEntity.ok(service.login(dto));
  }
}
