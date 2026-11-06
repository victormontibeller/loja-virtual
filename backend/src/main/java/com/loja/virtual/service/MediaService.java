package com.loja.virtual.service;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.exception.EntityNotFoundException;
import com.loja.virtual.exception.OperacaoException;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MediaService {
  private static final long MAX_ENTRADA = 5L * 1024 * 1024;
  private static final int MAX_DETALHE = 1200;
  private static final int MAX_MINIATURA = 480;
  private static final int BYTES_DETALHE = 5 * 1024 * 1024;
  private static final int BYTES_MINIATURA = 1024 * 1024;
  private static final String NOME =
      "[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}\\.png";
  private final LojaProperties config;
  private final AcessoService acesso;
  private final Semaphore processamentos = new Semaphore(2, true);
  private final Object[] locks = IntStream.range(0, 64).mapToObj(i -> new Object()).toArray();

  public MediaService(LojaProperties config, AcessoService acesso) {
    this.config = config;
    this.acesso = acesso;
  }

  public String salvar(MultipartFile arquivo) {
    acesso.admin();
    if (arquivo.isEmpty() || arquivo.getSize() > MAX_ENTRADA)
      throw OperacaoException.invalida("Envie uma imagem PNG ou JPEG de até 5 MiB.");
    iniciarProcessamento();
    try (var stream = arquivo.getInputStream()) {
      var imagem = decodificar(stream);
      var detalhe = codificar(imagem, MAX_DETALHE, BYTES_DETALHE);
      var miniatura = codificar(imagem, MAX_MINIATURA, BYTES_MINIATURA);
      Path dir = diretorio();
      Path miniaturas = subdiretorio(dir, "miniaturas");
      String nome = UUID.randomUUID() + ".png";
      Path destino = dir.resolve(nome);
      try {
        gravarAtomico(destino, detalhe);
        gravarAtomico(miniaturas.resolve(nome), miniatura);
      } catch (IOException e) {
        Files.deleteIfExists(destino);
        throw e;
      }
      return "/api/media/" + nome;
    } catch (IOException e) {
      throw OperacaoException.invalida(
          "Não foi possível processar a imagem. Envie um PNG ou JPEG válido.");
    } finally {
      processamentos.release();
    }
  }

  public ArquivoImagem ler(String nome, String tamanho) {
    if (!nome.matches(NOME)) throw new EntityNotFoundException();
    boolean miniatura =
        switch (tamanho) {
          case "detalhe" -> false;
          case "miniatura" -> true;
          default ->
              throw OperacaoException.invalida(
                  "O tamanho da imagem deve ser detalhe ou miniatura.");
        };
    try {
      Path dir = diretorio();
      Path original = dir.resolve(nome);
      validarArquivo(original);
      Path arquivo;
      // Travas de tamanho fixo impedem decodificações duplicadas sem acumular locks por URL.
      synchronized (locks[Math.floorMod(nome.hashCode(), locks.length)]) {
        arquivo = prepararLeitura(dir, original, nome, miniatura);
      }
      var attributes = validarArquivo(arquivo);
      Resource resource =
          new FileSystemResource(arquivo) {
            @Override
            public InputStream getInputStream() throws IOException {
              return Files.newInputStream(
                  arquivo, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
            }
          };
      String etag =
          "W/\""
              + nome
              + "-"
              + tamanho
              + "-"
              + attributes.size()
              + "-"
              + attributes.lastModifiedTime().toMillis()
              + "\"";
      return new ArquivoImagem(
          resource, attributes.size(), attributes.lastModifiedTime().toMillis(), etag);
    } catch (IOException | IllegalArgumentException e) {
      throw new EntityNotFoundException();
    }
  }

  private Path prepararLeitura(Path dir, Path original, String nome, boolean miniatura)
      throws IOException {
    Path cache = subdiretorio(dir, miniatura ? "miniaturas" : "detalhes").resolve(nome);
    if (Files.exists(cache, LinkOption.NOFOLLOW_LINKS)) {
      validarArquivo(cache);
      return cache;
    }
    if (!miniatura && detalheLimitado(original)) return original;
    iniciarProcessamento();
    try (var stream =
        Files.newInputStream(original, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
      // PNGs antigos continuam válidos. A derivada é limitada e o original é preservado.
      var imagem = decodificar(stream);
      var bytes =
          codificar(
              imagem,
              miniatura ? MAX_MINIATURA : MAX_DETALHE,
              miniatura ? BYTES_MINIATURA : BYTES_DETALHE);
      gravarAtomico(cache, bytes);
      return cache;
    } finally {
      processamentos.release();
    }
  }

  private boolean detalheLimitado(Path arquivo) throws IOException {
    if (Files.size(arquivo) > BYTES_DETALHE) return false;
    try (var stream =
            Files.newInputStream(arquivo, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
        var input = ImageIO.createImageInputStream(stream)) {
      var readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) throw new IOException();
      var reader = readers.next();
      try {
        reader.setInput(input);
        return reader.getFormatName().equalsIgnoreCase("png")
            && reader.getWidth(0) <= MAX_DETALHE
            && reader.getHeight(0) <= MAX_DETALHE;
      } finally {
        reader.dispose();
      }
    }
  }

  private BufferedImage decodificar(InputStream stream) throws IOException {
    try (var input = ImageIO.createImageInputStream(stream)) {
      var readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) throw new IOException("Imagem inválida.");
      var reader = readers.next();
      try {
        reader.setInput(input);
        String format = reader.getFormatName();
        if (!format.equalsIgnoreCase("png") && !format.equalsIgnoreCase("jpeg"))
          throw new IOException("Imagem inválida.");
        int width = reader.getWidth(0), height = reader.getHeight(0);
        if (width < 1
            || height < 1
            || width > 6000
            || height > 6000
            || (long) width * height > 20_000_000) throw new IOException("Imagem inválida.");
        return reader.read(0);
      } finally {
        reader.dispose();
      }
    }
  }

  private byte[] codificar(BufferedImage origem, int limite, int bytesMaximos) throws IOException {
    for (int lado = limite; lado >= 1; lado = Math.max(1, lado * 4 / 5)) {
      var imagem = dimensionar(origem, lado);
      var bytes = new ByteArrayOutputStream();
      var limitada =
          new OutputStream() {
            @Override
            public void write(int value) throws IOException {
              if (bytes.size() >= bytesMaximos) throw new IOException("Limite de imagem");
              bytes.write(value);
            }

            @Override
            public void write(byte[] value, int offset, int length) throws IOException {
              if ((long) bytes.size() + length > bytesMaximos)
                throw new IOException("Limite de imagem");
              bytes.write(value, offset, length);
            }
          };
      try {
        if (!ImageIO.write(imagem, "png", limitada)) throw new IOException();
        return bytes.toByteArray();
      } catch (IOException e) {
        if (lado == 1) throw e;
      }
    }
    throw new IOException();
  }

  private BufferedImage dimensionar(BufferedImage origem, int limite) {
    double escala = Math.min(1, (double) limite / Math.max(origem.getWidth(), origem.getHeight()));
    int width = Math.max(1, (int) Math.round(origem.getWidth() * escala));
    int height = Math.max(1, (int) Math.round(origem.getHeight() * escala));
    var destino =
        new BufferedImage(
            width,
            height,
            origem.getColorModel().hasAlpha()
                ? BufferedImage.TYPE_INT_ARGB
                : BufferedImage.TYPE_INT_RGB);
    var graphics = destino.createGraphics();
    try {
      graphics.setRenderingHint(
          RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      graphics.drawImage(origem, 0, 0, width, height, null);
    } finally {
      graphics.dispose();
    }
    return destino;
  }

  private Path diretorio() throws IOException {
    Path dir = Path.of(config.getMediaDir()).toAbsolutePath().normalize();
    Files.createDirectories(dir);
    if (Files.isSymbolicLink(dir) || !Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS))
      throw new IOException();
    return dir;
  }

  private Path subdiretorio(Path dir, String nome) throws IOException {
    Path sub = dir.resolve(nome);
    Files.createDirectories(sub);
    if (Files.isSymbolicLink(sub) || !Files.isDirectory(sub, LinkOption.NOFOLLOW_LINKS))
      throw new IOException();
    return sub;
  }

  private BasicFileAttributes validarArquivo(Path arquivo) throws IOException {
    var attributes =
        Files.readAttributes(arquivo, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
    if (!attributes.isRegularFile() || attributes.isSymbolicLink()) throw new IOException();
    return attributes;
  }

  private void gravarAtomico(Path destino, byte[] bytes) throws IOException {
    Path temp = Files.createTempFile(destino.getParent(), ".imagem-", ".tmp");
    try {
      Files.write(temp, bytes, StandardOpenOption.WRITE);
      Files.move(temp, destino, StandardCopyOption.ATOMIC_MOVE);
    } finally {
      Files.deleteIfExists(temp);
    }
  }

  private void iniciarProcessamento() {
    try {
      if (!processamentos.tryAcquire(10, TimeUnit.SECONDS))
        throw OperacaoException.indisponivel("MIDIA_OCUPADA");
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw OperacaoException.indisponivel("MIDIA_OCUPADA");
    }
  }

  public record ArquivoImagem(Resource conteudo, long tamanho, long modificadoEm, String etag) {}
}
