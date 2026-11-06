package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class OpenApiContratoTest {
  @Autowired MockMvc mvc;
  @Autowired JsonMapper json;

  @Test
  void documentaParametrosReaisEPayloadDosErros() throws Exception {
    var result =
        mvc.perform(get("/api/v3/api-docs").servletPath("/api"))
            .andExpect(status().isOk())
            .andReturn();
    var spec = json.readTree(result.getResponse().getContentAsString());
    var paths = spec.path("paths");
    for (var path :
        List.of("/produtos", "/admin/produtos", "/me/pedidos", "/admin/pedidos", "/admin/producao")) {
      var parameters = paths.path(path).path("get").path("parameters");
      var names = new ArrayList<String>();
      parameters.forEach(parameter -> names.add(parameter.path("name").asText()));
      assertThat(names).as(path).contains("page", "size", "sort").doesNotContain("p");
    }
    for (var operation :
        List.of(paths.path("/checkouts").path("post"), paths.path("/produtos").path("get"))) {
      for (var code : List.of("400", "401", "403", "404", "409", "429", "500", "503")) {
        assertThat(
                operation.path("responses").path(code).path("content")
                    .path("application/json").path("schema").path("$ref").asText())
            .as("Schema do erro %s", code)
            .isEqualTo("#/components/schemas/ErrorResponse");
      }
    }
    var properties = spec.path("components").path("schemas").path("ErrorResponse").path("properties");
    var unauthorized =
        mvc.perform(get("/api/me").servletPath("/api"))
            .andExpect(status().isUnauthorized())
            .andReturn();
    var actual = json.readTree(unauthorized.getResponse().getContentAsString());
    for (var field : List.of("timestamp", "status", "error", "code", "message", "path")) {
      assertThat(properties.has(field)).as("Schema: %s", field).isTrue();
      assertThat(actual.has(field)).as("Resposta real: %s", field).isTrue();
    }
    assertThat(actual.path("status").asInt()).isEqualTo(401);
    var schemas = spec.path("components").path("schemas");
    var solicitar = paths.path("/auth/recuperacao-senha").path("post");
    var redefinir = paths.path("/auth/redefinicao-senha").path("post");
    assertThat(solicitar.path("responses").has("202")).isTrue();
    assertThat(redefinir.path("responses").has("204")).isTrue();
    assertThat(solicitar.path("security").isMissingNode() || solicitar.path("security").isEmpty()).isTrue();
    assertThat(redefinir.path("security").isMissingNode() || redefinir.path("security").isEmpty()).isTrue();
    assertThat(schemas.path("RecuperacaoSenhaInput").path("properties").has("email")).isTrue();
    assertThat(schemas.path("RedefinicaoSenhaInput").path("properties").has("token")).isTrue();
    assertThat(schemas.path("RedefinicaoSenhaInput").path("properties").has("password")).isTrue();
    assertThat(schemas.path("RecuperacaoSenhaView").path("properties").path("message").path("readOnly").asBoolean()).isTrue();
    for (var name : List.of("ProdutoView", "SkuView")) {
      assertThat(schemas.path(name).path("properties").path("versao").path("readOnly").asBoolean())
          .as("Versao de saida: %s", name).isTrue();
    }
    for (var name : List.of("ProdutoInput", "SkuInput", "EstoqueInput")) {
      assertThat(schemas.path(name).path("properties").has("versao")).as(name).isTrue();
    }
    assertThat(schemas.path("EstoqueInput").path("required").toString()).contains("versao");
    assertThat(schemas.path("PedidoView").path("properties").path("reservaAtiva")
        .path("readOnly").asBoolean()).isTrue();
    var media = paths.path("/media/{nome}").path("get");
    assertThat(media.path("responses").path("200").path("content").path("image/png")
        .path("schema").path("format").asText()).isEqualTo("binary");
    var size = java.util.stream.StreamSupport.stream(media.path("parameters").spliterator(), false)
        .filter(parameter -> "tamanho".equals(parameter.path("name").asText())).findFirst().orElseThrow();
    assertThat(size.path("schema").path("enum").toString()).contains("detalhe", "miniatura");
    var export = System.getProperty("loja.openapi-export");
    if (export != null && !export.isBlank()) {
      Files.writeString(
          Path.of(export), json.writerWithDefaultPrettyPrinter().writeValueAsString(spec) + "\n");
    }
  }
}
