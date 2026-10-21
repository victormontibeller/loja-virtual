package com.loja.virtual.controller;

import com.loja.virtual.dto.ImagemView;
import com.loja.virtual.service.MediaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class MediaController {
  private final MediaService service;

  @SecurityRequirement(name = "bearerAuth")
  @PostMapping(value = "/admin/imagens", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @Operation(summary = "Enviar imagem do catálogo")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Operação concluída",
        useReturnTypeSchema = true)
  })
  public ResponseEntity<ImagemView> enviar(@RequestParam("arquivo") MultipartFile arquivo) {
    var url = service.salvar(arquivo);
    return ResponseEntity.created(URI.create(url)).body(new ImagemView(url));
  }

  @GetMapping(value = "/media/{nome}", produces = MediaType.IMAGE_PNG_VALUE)
  @Operation(
      summary = "Ler imagem dimensionada",
      description =
          "PNG de até 1200 px e 5 MiB; miniatura de até 480 px e 1 MiB. Mantém transparência e"
              + " proporção. PNGs antigos são dimensionados sob demanda sem alterar o original.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Imagem PNG dimensionada",
        content =
            @Content(
                mediaType = "image/png",
                schema = @Schema(type = "string", format = "binary"))),
    @ApiResponse(responseCode = "304", description = "Imagem não modificada")
  })
  public ResponseEntity<Resource> ler(
      @PathVariable String nome,
      @Parameter(
              description = "Tamanho da imagem",
              schema =
                  @Schema(
                      allowableValues = {"detalhe", "miniatura"},
                      defaultValue = "detalhe"))
          @RequestParam(defaultValue = "detalhe")
          String tamanho) {
    var imagem = service.ler(nome, tamanho);
    return ResponseEntity.ok()
        .contentType(MediaType.IMAGE_PNG)
        .cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(365)).cachePublic())
        .contentLength(imagem.tamanho())
        .lastModified(imagem.modificadoEm())
        .eTag(imagem.etag())
        .body(imagem.conteudo());
  }
}
