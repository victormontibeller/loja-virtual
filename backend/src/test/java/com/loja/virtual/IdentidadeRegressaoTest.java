package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.loja.virtual.dto.LoginDTO;
import com.loja.virtual.dto.PerfilInput;
import com.loja.virtual.dto.RegisterDTO;
import com.loja.virtual.model.Cliente;
import com.loja.virtual.model.Usuario;
import com.loja.virtual.model.enums.Role;
import com.loja.virtual.repository.ClienteRepository;
import com.loja.virtual.repository.UsuarioRepository;
import com.loja.virtual.service.JwtService;
import com.loja.virtual.validation.SenhaBcrypt;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(
    properties = {
      "loja.mercado-pago.recebedor-id=receiver-test",
      "loja.mercado-pago.webhook-secret=signature-test-only",
      "loja.conciliacao-ms=3600000"
    })
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(LojaFluxosTest.Fakes.class)
@ExtendWith(OutputCaptureExtension.class)
class IdentidadeRegressaoTest {
  @Autowired MockMvc mvc;
  @Autowired JsonMapper json;
  @Autowired ClienteRepository clientes;
  @Autowired UsuarioRepository usuarios;
  @Autowired JwtService jwt;

  @Test
  void cpfComMascaraEhCanonicoEConflitaComOutraConta(CapturedOutput output) throws Exception {
    var primeiro = usuario();
    var segundo = usuario();
    String cpf = cpfValido(primeiro.getCliente().getId());
    String mascara = mascarar(cpf);
    mvc.perform(perfil(primeiro, mascara))
        .andExpect(status().isOk())
        .andExpect(jsonPath("cpf").value(cpf));
    mvc.perform(perfil(primeiro, cpf)).andExpect(status().isOk());
    mvc.perform(perfil(segundo, cpf))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("code").value("CONFLITO"));
    assertThat(clientes.findById(primeiro.getCliente().getId()).orElseThrow().getCpfCnpj())
        .isEqualTo(cpf);
    assertThat(clientes.findById(segundo.getCliente().getId()).orElseThrow().getCpfCnpj()).isNull();
    assertThat(output.getAll()).doesNotContain(cpf, mascara);
  }

  @Test
  void completarDadosDaCompraPreservaONomeAlteradoEmOutraAba() throws Exception {
    var comprador = usuario();
    var bearer = "Bearer " + jwt.generateToken(comprador);
    var cpf = cpfValido(comprador.getCliente().getId());
    mvc.perform(put("/api/me").servletPath("/api").header("Authorization", bearer)
            .contentType("application/json")
            .content(json.writeValueAsString(new PerfilInput("Nome recém-editado", null, null))))
        .andExpect(status().isOk());
    var compra = "/api/me/dados-compra";
    mvc.perform(put(compra).servletPath("/api").header("Authorization", bearer)
            .contentType("application/json")
            .content(json.writeValueAsString(Map.of("cpf", mascarar(cpf), "telefone", "11999999999"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nome").value("Nome recém-editado"))
        .andExpect(jsonPath("$.cpf").value(cpf))
        .andExpect(jsonPath("$.telefone").value("11999999999"));
    for (var invalido : List.of(
        Map.of("cpf", "11111111111", "telefone", "11999999999"),
        Map.of("cpf", cpf, "telefone", "abc"), Map.of("cpf", cpf), Map.of("telefone", "11999999999"))) {
      mvc.perform(put(compra).servletPath("/api").header("Authorization", bearer)
              .contentType("application/json").content(json.writeValueAsString(invalido)))
          .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDACAO"));
    }
    mvc.perform(put(compra).servletPath("/api").header("Authorization", bearer)
            .contentType("application/json")
            .content(json.writeValueAsString(new PerfilInput("Nome antigo", cpf, "11999999999"))))
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("JSON_INVALIDO"));
    var salvo = clientes.findById(comprador.getCliente().getId()).orElseThrow();
    assertThat(salvo.getNome()).isEqualTo("Nome recém-editado");
    assertThat(salvo.getCpfCnpj()).isEqualTo(cpf);
    assertThat(salvo.getTelefone()).isEqualTo("11999999999");
  }

  @Test
  void cpfInvalidoEhRejeitadoAntesDaNormalizacao() throws Exception {
    var usuario = usuario();
    mvc.perform(perfil(usuario, "123.456.789-00"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("code").value("VALIDACAO"));
    assertThat(clientes.findById(usuario.getCliente().getId()).orElseThrow().getCpfCnpj()).isNull();
  }

  @Test
  void cpfUnicoEmAtualizacoesHttpConcorrentes(CapturedOutput output) throws Exception {
    var primeiro = usuario();
    var segundo = usuario();
    String cpf = cpfValido(primeiro.getCliente().getId());
    var preparados = new CountDownLatch(2);
    var iniciar = new CountDownLatch(1);
    try (var executor = Executors.newFixedThreadPool(2)) {
      var a = executor.submit(() -> {
        preparados.countDown();
        assertThat(iniciar.await(10, TimeUnit.SECONDS)).isTrue();
        return mvc.perform(perfil(primeiro, cpf)).andReturn().getResponse().getStatus();
      });
      var b = executor.submit(() -> {
        preparados.countDown();
        assertThat(iniciar.await(10, TimeUnit.SECONDS)).isTrue();
        return mvc.perform(perfil(segundo, mascarar(cpf))).andReturn().getResponse().getStatus();
      });
      assertThat(preparados.await(10, TimeUnit.SECONDS)).isTrue();
      iniciar.countDown();
      assertThat(List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS)))
          .containsExactlyInAnyOrder(200, 409);
    }
    long donos = clientes.findAllById(List.of(primeiro.getCliente().getId(), segundo.getCliente().getId()))
        .stream().filter(c -> cpf.equals(c.getCpfCnpj())).count();
    assertThat(donos).isEqualTo(1);
    assertThat(output.getAll()).doesNotContain(cpf, mascarar(cpf));
  }

  @Test
  void senhaUnicodeAcimaDe72BytesTemErroExplicitoSemCriarConta(CapturedOutput output) throws Exception {
    String email = UUID.randomUUID() + "@example.test";
    String senha = "á".repeat(40);
    mvc.perform(post("/api/auth/register").servletPath("/api").contentType("application/json")
            .content(json.writeValueAsString(new RegisterDTO("Comprador teste", email, senha))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("code").value("SENHA_INVALIDA"))
        .andExpect(jsonPath("message").value(SenhaBcrypt.MENSAGEM));
    mvc.perform(post("/api/auth/login").servletPath("/api").contentType("application/json")
            .content(json.writeValueAsString(new LoginDTO(email, senha))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("code").value("SENHA_INVALIDA"));
    assertThat(usuarios.existsByUsername(email)).isFalse();
    assertThat(output.getAll()).doesNotContain(senha);
  }

  @ParameterizedTest
  @ValueSource(strings = {"ascii", "acentos", "emoji", "minimo"})
  void senhaNoLimiteEhPreservadaNoCadastroELogin(String tipo) throws Exception {
    String senha = switch (tipo) {
      case "acentos" -> "á".repeat(36);
      case "emoji" -> "🔑".repeat(18);
      case "minimo" -> "abcdef1234";
      default -> "a".repeat(72);
    };
    String email = UUID.randomUUID() + "@example.test";
    mvc.perform(post("/api/auth/register").servletPath("/api").contentType("application/json")
            .content(json.writeValueAsString(new RegisterDTO("Comprador teste", email, senha))))
        .andExpect(status().isCreated());
    mvc.perform(post("/api/auth/login").servletPath("/api").contentType("application/json")
            .content(json.writeValueAsString(new LoginDTO(email, senha))))
        .andExpect(status().isOk());
  }

  private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder perfil(
      Usuario usuario, String cpf) throws Exception {
    return put("/api/me").servletPath("/api").header("Authorization", "Bearer " + jwt.generateToken(usuario))
        .contentType("application/json")
        .content(json.writeValueAsString(new PerfilInput("Comprador teste", cpf, "11999999999")));
  }

  private Usuario usuario() {
    var cliente = new Cliente();
    cliente.setNome("Comprador teste");
    cliente.setEmail(UUID.randomUUID() + "@example.test");
    clientes.save(cliente);
    return usuarios.save(Usuario.builder().username(cliente.getEmail()).password("not-used-in-test")
        .role(Role.USER).cliente(cliente).build());
  }

  static String cpfValido(long id) {
    var cpf = new StringBuilder(String.format("%09d", id % 1_000_000_000L));
    for (int tamanho = 9; tamanho <= 10; tamanho++) {
      int soma = 0;
      for (int i = 0; i < tamanho; i++) soma += (cpf.charAt(i) - '0') * (tamanho + 1 - i);
      int resto = soma % 11;
      cpf.append(resto < 2 ? 0 : 11 - resto);
    }
    return cpf.toString();
  }

  static String mascarar(String cpf) {
    return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9);
  }
}
