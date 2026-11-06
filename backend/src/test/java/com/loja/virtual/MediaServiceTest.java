package com.loja.virtual;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.controller.MediaController;
import com.loja.virtual.exception.EntityNotFoundException;
import com.loja.virtual.exception.GlobalExceptionHandler;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.service.AcessoService;
import com.loja.virtual.service.MediaService;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class MediaServiceTest {
  @TempDir Path dir;
  MediaService service;
  AcessoService acesso;
  MockMvc mvc;

  @BeforeEach
  void setup() {
    var properties = new LojaProperties();
    properties.setMediaDir(dir.toString());
    acesso = mock(AcessoService.class);
    service = new MediaService(properties, acesso);
    mvc =
        MockMvcBuilders.standaloneSetup(new MediaController(service))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void jpegGrandeNaoExpandeSemLimiteEGeraMiniatura() throws Exception {
    var imagem = ruido(4000, 4000);
    var bytes = new ByteArrayOutputStream();
    var writer = ImageIO.getImageWritersByFormatName("jpeg").next();
    try (var output = ImageIO.createImageOutputStream(bytes)) {
      writer.setOutput(output);
      var params = writer.getDefaultWriteParam();
      params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
      params.setCompressionQuality(0.10f);
      writer.write(null, new IIOImage(imagem, null, null), params);
    } finally {
      writer.dispose();
    }
    assertThat(bytes.size()).isBetween(1_000_000, 5 * 1024 * 1024);
    String nome = salvar(bytes.toByteArray());
    var detalhe = service.ler(nome, "detalhe");
    var miniatura = service.ler(nome, "miniatura");
    assertThat(detalhe.tamanho()).isLessThanOrEqualTo(5 * 1024 * 1024);
    assertThat(miniatura.tamanho()).isLessThanOrEqualTo(1024 * 1024);
    assertThat(dimensoes(detalhe.conteudo())).containsExactly(1200, 1200);
    assertThat(dimensoes(miniatura.conteudo())).containsExactly(480, 480);
    System.out.printf(
        "REGRESSION media bytes: entrada=%d, detalhe=%d, miniatura=%d%n",
        bytes.size(), detalhe.tamanho(), miniatura.tamanho());
    verify(acesso).admin();
  }

  @Test
  void preservaTransparenciaProporcaoENaoAmpliaImagemPequena() throws Exception {
    var imagem = new BufferedImage(80, 40, BufferedImage.TYPE_INT_ARGB);
    imagem.setRGB(40, 20, 0x80ff0000);
    String nome = salvar(png(imagem));
    for (String tamanho : new String[] {"detalhe", "miniatura"}) {
      try (var stream = service.ler(nome, tamanho).conteudo().getInputStream()) {
        var lida = ImageIO.read(stream);
        assertThat(lida.getWidth()).isEqualTo(80);
        assertThat(lida.getHeight()).isEqualTo(40);
        assertThat(lida.getRGB(0, 0) >>> 24).isZero();
        assertThat(lida.getRGB(40, 20) >>> 24).isEqualTo(128);
      }
    }
  }

  @Test
  void pngAntigoGrandeEhLimitadoTambemNoGetPadraoSemAlterarOriginal() throws Exception {
    String nome = UUID.randomUUID() + ".png";
    byte[] original = png(ruido(2000, 1600));
    assertThat(original.length).isGreaterThan(5 * 1024 * 1024);
    Files.write(dir.resolve(nome), original);
    try (var pool = Executors.newFixedThreadPool(6)) {
      var tasks =
          IntStream.range(0, 6)
              .mapToObj(i -> (Callable<Long>) () -> service.ler(nome, "detalhe").tamanho())
              .toList();
      for (var result : pool.invokeAll(tasks))
        assertThat(result.get()).isLessThanOrEqualTo(5L * 1024 * 1024);
    }
    assertThat(Files.readAllBytes(dir.resolve(nome))).isEqualTo(original);
    assertThat(dimensoes(service.ler(nome, "detalhe").conteudo())).containsExactly(1200, 960);
    assertThat(dimensoes(service.ler(nome, "miniatura").conteudo())).containsExactly(480, 384);
    var cached = dir.resolve("detalhes").resolve(nome);
    var modificado = Files.getLastModifiedTime(cached);
    service.ler(nome, "detalhe");
    assertThat(Files.getLastModifiedTime(cached)).isEqualTo(modificado);
    try (var files = Files.walk(dir)) {
      assertThat(files.noneMatch(path -> path.toString().endsWith(".tmp"))).isTrue();
    }
  }

  @Test
  void primeiraVitrineGeraVariasMiniaturasConcorrentesSemFalhasDeSaturacao() throws Exception {
    byte[] original = png(new BufferedImage(1600, 1000, BufferedImage.TYPE_INT_ARGB));
    var nomes = IntStream.range(0, 6).mapToObj(i -> UUID.randomUUID() + ".png").toList();
    for (var nome : nomes) Files.write(dir.resolve(nome), original);
    try (var pool = Executors.newFixedThreadPool(6)) {
      var tasks =
          nomes.stream()
              .map(
                  nome ->
                      (Callable<int[]>) () -> dimensoes(service.ler(nome, "miniatura").conteudo()))
              .toList();
      for (var result : pool.invokeAll(tasks)) assertThat(result.get()).containsExactly(480, 300);
    }
  }

  @Test
  void getEntregaResourceComCacheEtagE304() throws Exception {
    String nome = salvar(png(new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB)));
    var resource = service.ler(nome, "detalhe");
    assertThat(resource.conteudo()).isInstanceOf(Resource.class);
    var result =
        mvc.perform(get("/media/" + nome))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/png"))
            .andExpect(header().string("Content-Length", Long.toString(resource.tamanho())))
            .andExpect(header().string("Cache-Control", "max-age=31536000, public"))
            .andExpect(header().exists("ETag"))
            .andExpect(header().exists("Last-Modified"))
            .andReturn();
    assertThat(result.getResponse().getContentAsByteArray()).hasSize((int) resource.tamanho());
    String etag = result.getResponse().getHeader("ETag");
    mvc.perform(get("/media/" + nome).header("If-None-Match", etag))
        .andExpect(status().isNotModified())
        .andExpect(content().bytes(new byte[0]));
    mvc.perform(get("/media/" + nome).param("tamanho", "miniatura").header("If-None-Match", etag))
        .andExpect(status().isOk());
  }

  @Test
  void rejeitaTraversalSymlinkDeArquivoEDiretorioDeCache() throws Exception {
    String nome = UUID.randomUUID() + ".png";
    Path destino = dir.resolve("alvo.png");
    Files.write(destino, png(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB)));
    Files.createSymbolicLink(dir.resolve(nome), destino);
    assertThatThrownBy(() -> service.ler(nome, "detalhe"))
        .isInstanceOf(EntityNotFoundException.class);
    assertThatThrownBy(() -> service.ler("../alvo.png", "detalhe"))
        .isInstanceOf(EntityNotFoundException.class);
    Files.delete(dir.resolve(nome));
    Files.copy(destino, dir.resolve(nome));
    Path externo = Files.createTempDirectory(dir, "outro-");
    Files.createSymbolicLink(dir.resolve("detalhes"), externo);
    assertThatThrownBy(() -> service.ler(nome, "detalhe"))
        .isInstanceOf(EntityNotFoundException.class);
    Files.delete(dir.resolve("detalhes"));
    Files.createSymbolicLink(dir.resolve("miniaturas"), externo);
    assertThatThrownBy(() -> service.ler(nome, "miniatura"))
        .isInstanceOf(EntityNotFoundException.class);
    Files.delete(dir.resolve("miniaturas"));
    Files.createDirectory(dir.resolve("miniaturas"));
    Files.createSymbolicLink(dir.resolve("miniaturas").resolve(nome), destino);
    assertThatThrownBy(() -> service.ler(nome, "miniatura"))
        .isInstanceOf(EntityNotFoundException.class);
  }

  @Test
  void streamNaoSegueArquivoSubstituidoPorSymlink() throws Exception {
    String nome = salvar(png(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB)));
    var recurso = service.ler(nome, "detalhe").conteudo();
    Path outro = Files.createTempFile(dir, "privado-", ".txt");
    Files.writeString(outro, "conteudo privado");
    Files.delete(dir.resolve(nome));
    Files.createSymbolicLink(dir.resolve(nome), outro);
    assertThatThrownBy(recurso::getInputStream).isInstanceOf(java.io.IOException.class);
  }

  @Test
  void tipoInvalidoRetorna400EArquivoAusente404() throws Exception {
    String nome = salvar(png(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB)));
    mvc.perform(get("/media/" + nome).param("tamanho", "../../alvo"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALIDO"));
    mvc.perform(get("/media/" + UUID.randomUUID() + ".png"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NAO_ENCONTRADO"));
  }

  @Test
  void mantemLimitesDeEntradaFormatoEDimensoes() throws Exception {
    assertThatThrownBy(() -> salvar(new byte[5 * 1024 * 1024 + 1]))
        .isInstanceOf(OperacaoException.class);
    assertThatThrownBy(() -> salvar("<svg/>".getBytes())).isInstanceOf(OperacaoException.class);
    byte[] grande = png(new BufferedImage(5000, 4100, BufferedImage.TYPE_BYTE_GRAY));
    assertThatThrownBy(() -> salvar(grande)).isInstanceOf(OperacaoException.class);
  }

  private String salvar(byte[] bytes) {
    return service
        .salvar(new MockMultipartFile("arquivo", "foto.jpg", "image/jpeg", bytes))
        .substring("/api/media/".length());
  }

  private static int[] dimensoes(Resource resource) throws Exception {
    try (var stream = resource.getInputStream()) {
      var imagem = ImageIO.read(stream);
      return new int[] {imagem.getWidth(), imagem.getHeight()};
    }
  }

  private static byte[] png(BufferedImage imagem) throws Exception {
    var bytes = new ByteArrayOutputStream();
    ImageIO.write(imagem, "png", bytes);
    return bytes.toByteArray();
  }

  private static BufferedImage ruido(int width, int height) {
    var imagem = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    var random = new Random(4);
    int[] linha = new int[width];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) linha[x] = random.nextInt(0x1000000);
      imagem.setRGB(0, y, width, 1, linha, 0, width);
    }
    return imagem;
  }
}
