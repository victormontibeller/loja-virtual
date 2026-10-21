package com.loja.virtual.controller;

import com.loja.virtual.service.WebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WebhookController {
  private final WebhookService service;

  @PostMapping("/webhooks/mercadopago")
  @Operation(summary = "Receber notificação assinada")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<Void> receber(
      @RequestParam(name = "data.id", required = false) String id,
      @RequestHeader(name = "x-request-id", required = false) String requestId,
      @RequestHeader(name = "x-signature", required = false) String signature) {
    service.receber(id, requestId, signature);
    return ResponseEntity.ok().build();
  }
}
