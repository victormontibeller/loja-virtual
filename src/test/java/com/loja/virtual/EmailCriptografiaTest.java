package com.loja.virtual;

import static org.assertj.core.api.Assertions.*;

import com.loja.virtual.config.RecuperacaoProperties;
import com.loja.virtual.gateway.EmailEnvioException;
import com.loja.virtual.gateway.EmailGateway.Mensagem;
import com.loja.virtual.service.EmailCriptografia;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class EmailCriptografiaTest {
  private final RecuperacaoProperties properties = new RecuperacaoProperties();
  private final EmailCriptografia criptografia = new EmailCriptografia(properties, new JsonMapper());
  private final Mensagem mensagem =
      new Mensagem(
          "Loja <loja@example.test>",
          "cliente@example.test",
          "Recuperação de senha 🔑",
          "<a href=\"https://loja.example/#token=segredo-do-link\">Redefinir</a>",
          "https://loja.example/#token=segredo-do-link");

  @Test
  void protegeConteudoComNonceAleatorioEPreservaMensagemExata() {
    properties.setChave("01".repeat(32));
    assertThat(criptografia.configurada()).isTrue();
    String primeiro = criptografia.cifrar(mensagem);
    String segundo = criptografia.cifrar(mensagem);
    assertThat(primeiro).isNotEqualTo(segundo);
    assertThat(criptografia.decifrar(primeiro)).isEqualTo(mensagem);
    assertThat(criptografia.decifrar(segundo)).isEqualTo(mensagem);
    assertThat(new String(Base64.getDecoder().decode(primeiro), StandardCharsets.UTF_8))
        .doesNotContain("segredo-do-link", "cliente@example.test", "Recuperação");
    assertThat(mensagem.toString()).doesNotContain("segredo-do-link", "cliente@example.test");
  }

  @Test
  void rejeitaAlteracaoDoNonceConteudoTagOuVersaoSemExporCausa() {
    properties.setChave("02".repeat(32));
    byte[] original = Base64.getDecoder().decode(criptografia.cifrar(mensagem));
    for (int indice : new int[] {0, 1, 13, original.length - 1}) {
      byte[] alterado = original.clone();
      alterado[indice] ^= 1;
      String conteudo = Base64.getEncoder().encodeToString(alterado);
      var erro = catchThrowableOfType(() -> criptografia.decifrar(conteudo), EmailEnvioException.class);
      assertThat(erro.getCodigo()).isEqualTo("EMAIL_CONTEUDO_INVALIDO");
      assertThat(erro.isTransitoria()).isFalse();
      assertThat(erro.getCause()).isNull();
      assertThat(erro.getMessage()).doesNotContain("segredo-do-link", "cliente@example.test");
    }
  }

  @Test
  void rejeitaChaveDiferenteEEnvelopeInvalido() {
    properties.setChave("03".repeat(32));
    String cifrado = criptografia.cifrar(mensagem);
    properties.setChave("04".repeat(32));
    assertThatThrownBy(() -> criptografia.decifrar(cifrado)).isInstanceOf(EmailEnvioException.class);
    for (String conteudo : new String[] {null, "", "segredo-do-link", "AA=="}) {
      var erro = catchThrowableOfType(() -> criptografia.decifrar(conteudo), EmailEnvioException.class);
      assertThat(erro.getCodigo()).isEqualTo("EMAIL_CONTEUDO_INVALIDO");
      assertThat(erro.getCause()).isNull();
    }
  }

  @Test
  void exigeChaveAes256HexadecimalSemCriarSegredoPadrao() {
    for (String chave : new String[] {null, "", "01".repeat(16), "x".repeat(64), "01".repeat(33)}) {
      properties.setChave(chave);
      assertThat(criptografia.configurada()).isFalse();
      var erro = catchThrowableOfType(() -> criptografia.cifrar(mensagem), EmailEnvioException.class);
      assertThat(erro.getCodigo()).isEqualTo("EMAIL_CRIPTOGRAFIA_NAO_CONFIGURADA");
      assertThat(erro.getCause()).isNull();
    }
  }
}
