package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

public record RecuperacaoSenhaView(
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY) String message) {
  public static RecuperacaoSenhaView aceita() {
    return new RecuperacaoSenhaView(
        "Se houver uma conta com esse e-mail, você receberá as instruções para redefinir sua senha.");
  }
}
