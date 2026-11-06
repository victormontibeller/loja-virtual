package com.loja.virtual.config;

import com.loja.virtual.exception.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  private static final String SECURITY_SCHEME_NAME = "bearerAuth";
  private static final Map<String, String> ERRORS =
      Map.of(
          "400", "Entrada inválida",
          "401", "Autenticação necessária",
          "403", "Acesso negado",
          "404", "Recurso não encontrado",
          "409", "Conflito de estado ou integridade",
          "429", "Limite de solicitações excedido",
          "500", "Erro interno",
          "503", "Integração indisponível");

  /** Envelope compartilhado pelo advice e pelos handlers de autenticação/autorização. */
  @Bean
  public OpenApiCustomizer documentarErros() {
    return api -> {
      ModelConverters.getInstance(true)
          .read(ErrorResponse.class)
          .forEach(api.getComponents()::addSchemas);
      api.getPaths().values().stream()
          .flatMap(path -> path.readOperations().stream())
          .forEach(
              operation ->
                  ERRORS.forEach(
                      (status, description) ->
                          operation.getResponses().addApiResponse(status, erro(description))));
    };
  }

  private static ApiResponse erro(String description) {
    return new ApiResponse()
        .description(description)
        .content(
            new Content()
                .addMediaType(
                    "application/json",
                    new MediaType()
                        .schema(new Schema<>().$ref("#/components/schemas/ErrorResponse"))));
  }

  @Bean
  public OpenAPI lojaVirtualOpenAPI() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Loja 3D API")
                .description(
                    "Catálogo público, conta própria, checkout idempotente e administração da Loja"
                        + " 3D.")
                .version("v2.0.0")
                .contact(
                    new Contact()
                        .name("Equipe Loja Virtual")
                        .email("victormontibeller@hotmail.com"))
                .license(new License().name("Uso interno")))
        .addServersItem(new Server().description("Ambiente local").url("/api"))
        .externalDocs(
            new ExternalDocumentation()
                .description("Repositório do projeto")
                .url("https://github.com"))
        .components(
            new Components()
                .addSecuritySchemes(
                    SECURITY_SCHEME_NAME,
                    new SecurityScheme()
                        .name(SECURITY_SCHEME_NAME)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Informe o token JWT obtido em POST /api/auth/login")));
  }
}
