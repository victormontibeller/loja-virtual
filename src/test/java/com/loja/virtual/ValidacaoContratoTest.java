package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.loja.virtual.dto.RegisterDTO;
import com.loja.virtual.validation.SenhaBcrypt;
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
class ValidacaoContratoTest {
  @Autowired MockMvc mvc;
  @Autowired JsonMapper json;

  @Test
  void retornaMensagensDoDtoEmOrdemEstavelSemExporValores() throws Exception {
    String body =
        """
        {"nome":"x","email":"EMAIL_PRIVADO_INVALIDO","password":"SEGREDO"}
        """;
    String expected =
        "A senha deve ter entre 10 e 72 caracteres. Informe um email válido. "
            + "O nome deve ter entre 3 e 100 caracteres.";
    for (int tentativa = 0; tentativa < 2; tentativa++) {
      var result =
          mvc.perform(
                  post("/api/auth/register")
                      .servletPath("/api")
                      .contentType("application/json")
                      .content(body))
              .andExpect(status().isBadRequest())
              .andExpect(jsonPath("code").value("VALIDACAO"))
              .andExpect(jsonPath("message").value(expected))
              .andExpect(jsonPath("path").value("uri=/api/auth/register"))
              .andReturn();
      var response = json.readTree(result.getResponse().getContentAsString());
      assertThat(response.size()).isEqualTo(6);
      assertThat(response.has("timestamp")).isTrue();
      assertThat(response.path("error").asText()).isEqualTo("Bad Request");
      assertThat(response.toString()).doesNotContain("EMAIL_PRIVADO_INVALIDO", "SEGREDO");
    }
  }

  @Test
  void validaElementosNulosEItensAninhadosSemDuplicarMensagens() throws Exception {
    mvc.perform(
            post("/api/fretes/cotacoes")
                .servletPath("/api")
                .with(user("comprador").roles("USER"))
                .contentType("application/json")
                .content(
                    """
                    {"enderecoId":1,"itens":[null,{"skuId":0,"quantidade":0},{"skuId":0,"quantidade":0}]}
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("code").value("VALIDACAO"))
        .andExpect(
            jsonPath("message")
                .value(
                    "A quantidade deve ser de pelo menos 1 unidade. "
                        + "O ID do SKU deve ser maior que zero. O item não pode ser nulo."));
  }

  @Test
  void mensagensDePerfilNaoRefletemCpfOuTelefoneRejeitados() throws Exception {
    var result =
        mvc.perform(
                put("/api/me")
                    .servletPath("/api")
                    .with(user("comprador").roles("USER"))
                    .contentType("application/json")
                    .content(
                        """
                        {"nome":"Comprador","cpf":"11111111111","telefone":"TELEFONE_PRIVADO"}
                        """))
            .andExpect(status().isBadRequest())
            .andExpect(
                jsonPath("message")
                    .value(
                        "Informe um CPF válido. "
                            + "O telefone deve conter de 10 a 15 dígitos, sem pontuação."))
            .andReturn();
    assertThat(result.getResponse().getContentAsString())
        .doesNotContain("11111111111", "TELEFONE_PRIVADO");
  }

  @Test
  void mantemPrioridadeDoLimiteBcrypt() throws Exception {
    mvc.perform(
            post("/api/auth/register")
                .servletPath("/api")
                .contentType("application/json")
                .content(json.writeValueAsString(new RegisterDTO("x", "invalido", "á".repeat(40)))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("code").value("SENHA_INVALIDA"))
        .andExpect(jsonPath("message").value(SenhaBcrypt.MENSAGEM));
  }

  @Test
  void mantemErroGenericoParaJsonDesconhecido() throws Exception {
    var result =
        mvc.perform(
                post("/api/auth/register")
                    .servletPath("/api")
                    .contentType("application/json")
                    .content(
                        """
                        {"nome":"Comprador","email":"user@example.test","password":"senha-segura-123","CAMPO_PRIVADO":"VALOR_PRIVADO"}
                        """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("code").value("JSON_INVALIDO"))
            .andExpect(jsonPath("message").value("JSON mal formatado ou campo inválido."))
            .andReturn();
    assertThat(result.getResponse().getContentAsString())
        .doesNotContain("CAMPO_PRIVADO", "VALOR_PRIVADO", "senha-segura-123");
  }
}
