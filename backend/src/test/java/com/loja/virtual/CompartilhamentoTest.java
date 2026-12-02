package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "loja.api-publica-url=https://catalogo.example.test/loja/api")
class CompartilhamentoTest extends LojaTestBase {
  @Test
  void entregaPreviaDaOpcaoEsgotadaNoHtmlComTextoEscapado() throws Exception {
    tx.executeWithoutResult(t -> {
      var sku = skus.findById(pronta.getId()).orElseThrow();
      sku.setEstoque(0);
      sku.setCor("Azul & dourado");
      sku.setImagens(List.of("/api/media/ab-cd.png"));
      sku.getProduto().setNome("Peça <especial>");
    });
    var slug = pronta.getProduto().getSlug();
    var html = mvc.perform(get("/api/produtos/" + slug + "/compartilhar")
            .servletPath("/api").param("sku", pronta.getId().toString()))
        .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
        .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    assertThat(html).contains("og:title", "Peça &lt;especial&gt;", "Azul &amp; dourado",
        "og:image", "https://catalogo.example.test/loja/api/media/ab-cd.png", "/produto/" + slug + "?sku=" + pronta.getId());
  }

  @Test
  void opcaoInativaUsaSomenteDadosPublicosDoProduto() throws Exception {
    tx.executeWithoutResult(t -> {
      var sku = skus.findById(pronta.getId()).orElseThrow();
      sku.setAtivo(false);
      sku.setCor("Variação privada");
      sku.setImagens(List.of("/api/media/aaa.png"));
      sku.getProduto().getImagens().add("/api/media/bbb.png");
    });
    var html = mvc.perform(get("/api/produtos/" + pronta.getProduto().getSlug() + "/compartilhar")
            .servletPath("/api").param("sku", pronta.getId().toString()))
        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    assertThat(html).contains("/api/media/bbb.png").doesNotContain("Variação privada", "/api/media/aaa.png");
  }
}
