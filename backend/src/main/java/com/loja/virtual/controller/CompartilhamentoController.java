package com.loja.virtual.controller;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.dto.SkuView;
import com.loja.virtual.service.CatalogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequiredArgsConstructor
@Tag(name = "Catálogo público")
public class CompartilhamentoController {
  private final CatalogoService catalogo;
  private final LojaProperties config;

  @Value("${server.port:8080}")
  private int portaServidor;

  @GetMapping(value = "/produtos/{slug}/compartilhar", produces = MediaType.TEXT_HTML_VALUE)
  @Operation(summary = "Abrir a variação compartilhada com prévia de nome e foto")
  public String compartilhar(@PathVariable String slug, @RequestParam long sku) {
    var produto = catalogo.produto(slug);
    var opcao = produto.skus().stream().filter(s -> s.ativo() && s.id() == sku).findFirst();
    var titulo = opcao
        .map(s -> String.join(" · ", produto.nome(), s.material(), s.cor(), s.tamanho()))
        .orElse(produto.nome());
    var fotos = opcao.map(SkuView::imagens).filter(lista -> !lista.isEmpty())
        .orElse(produto.imagens());
    var api = baseApi();
    var url = api.cloneBuilder().pathSegment("produtos", produto.slug(), "compartilhar")
        .queryParam("sku", sku).build().encode().toUriString();
    var destino = UriComponentsBuilder.fromUriString(config.getFrontendUrl())
        .pathSegment("produto", produto.slug()).queryParam("sku", sku).build().encode().toUriString();
    String imagem = "";
    if (!fotos.isEmpty()) {
      String nome = fotos.getFirst().substring("/api/media/".length());
      var endereco = api.pathSegment("media", nome).build().encode().toUriString();
      imagem = "<meta property=\"og:image\" content=\"" + escapar(endereco) + "\">";
    }
    return """
        <!doctype html>
        <html lang="pt-BR"><head><meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <title>%1$s | Loja 3D</title>
        <meta property="og:type" content="website">
        <meta property="og:site_name" content="Loja 3D">
        <meta property="og:title" content="%1$s">
        <meta property="og:description" content="%2$s">
        <meta property="og:url" content="%3$s">
        %4$s
        <meta http-equiv="refresh" content="0;url=%5$s">
        </head><body><a href="%5$s">Ver %1$s na Loja 3D</a></body></html>
        """.formatted(escapar(titulo), escapar(produto.descricao()), escapar(url), imagem, escapar(destino));
  }

  private UriComponentsBuilder baseApi() {
    if (!config.getApiPublicaUrl().isBlank())
      return UriComponentsBuilder.fromUriString(config.getApiPublicaUrl());
    var origem = URI.create(config.getFrontendUrl());
    var base = UriComponentsBuilder.fromUri(origem).replacePath("/api");
    if ("localhost".equals(origem.getHost()) || "127.0.0.1".equals(origem.getHost()))
      base.port(portaServidor);
    return base;
  }

  private static String escapar(String texto) {
    return HtmlUtils.htmlEscape(texto, "UTF-8");
  }
}
