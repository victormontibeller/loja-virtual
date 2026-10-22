package com.loja.virtual.exception;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ErrorResponse(
    Instant timestamp,
    int status,
    String error,
    String code,
    @Schema(
            description =
                "Mensagem segura em PT-BR. Em VALIDACAO, reúne até oito mensagens literais dos"
                    + " DTOs, sem duplicatas e em ordem alfabética, sem expor valores rejeitados.")
        String message,
    String path) {}
