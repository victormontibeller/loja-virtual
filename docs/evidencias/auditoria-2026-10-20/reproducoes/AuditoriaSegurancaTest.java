package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.loja.virtual.dto.RegisterDTO;
import jakarta.validation.Validator;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

/** Temporary executable audit evidence, not a regression asserting desired behavior. */
@SpringBootTest(properties = {
  "loja.mercado-pago.recebedor-id=receiver-test",
  "loja.mercado-pago.webhook-secret=signature-test-only",
  "loja.conciliacao-ms=3600000"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(LojaFluxosTest.Fakes.class)
class AuditoriaSegurancaTest {
  @Autowired MockMvc mvc;
  @Autowired JsonMapper json;
  @Autowired Validator validator;

  @Test
  void documentaCpfDuplicadoComMascarasDiferentes() throws Exception {
    String digits = cpfSintetico();
    String masked = digits.substring(0, 3) + "." + digits.substring(3, 6) + "."
        + digits.substring(6, 9) + "-" + digits.substring(9);
    String a = registrar("audit-cpf-a-" + UUID.randomUUID() + "@example.test");
    String b = registrar("audit-cpf-b-" + UUID.randomUUID() + "@example.test");
    atualizarCpf(a, digits);
    atualizarCpf(b, masked);
    System.out.println("AUDIT CPF: two accounts accepted the same synthetic CPF, with and without punctuation");
  }

  @Test
  void documentaSenhaUnicodeValidaNoDtoMasRejeitadaPeloEncoder() throws Exception {
    String password = "á".repeat(40);
    var input = new RegisterDTO("Conta auditoria", "audit-unicode-" + UUID.randomUUID() + "@example.test", password);
    assertThat(password.length()).isEqualTo(40);
    assertThat(password.getBytes(StandardCharsets.UTF_8)).hasSize(80);
    assertThat(validator.validate(input)).isEmpty();
    mvc.perform(post("/api/auth/register").servletPath("/api")
        .contentType("application/json").content(json.writeValueAsString(input)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALIDO"));
    System.out.println("AUDIT PASSWORD: 40 characters / 80 UTF-8 bytes pass DTO but API returns 400 INVALIDO");
  }

  private String registrar(String email) throws Exception {
    var result = mvc.perform(post("/api/auth/register").servletPath("/api")
        .contentType("application/json").content(json.writeValueAsString(Map.of(
          "nome", "Conta auditoria", "email", email, "password", "audit-test-only-password"))))
        .andExpect(status().isCreated()).andReturn();
    return json.readTree(result.getResponse().getContentAsString()).path("accessToken").asText();
  }

  private void atualizarCpf(String token, String cpf) throws Exception {
    mvc.perform(put("/api/me").servletPath("/api").header("Authorization", "Bearer " + token)
        .contentType("application/json").content(json.writeValueAsString(Map.of(
          "nome", "Conta auditoria", "cpf", cpf, "telefone", "11999999999"))))
        .andExpect(status().isOk()).andExpect(jsonPath("$.cpf").value(cpf));
  }

  private String cpfSintetico() {
    String base = String.format("%09d", java.util.concurrent.ThreadLocalRandom.current().nextInt(100000000, 999999999));
    for (int length = 9; length < 11; length++) {
      int sum = 0;
      for (int i = 0; i < length; i++) sum += (base.charAt(i) - '0') * (length + 1 - i);
      int digit = 11 - sum % 11;
      base += digit > 9 ? 0 : digit;
    }
    return base;
  }
}
