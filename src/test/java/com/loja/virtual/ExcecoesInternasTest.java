package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.dto.LoginDTO;
import com.loja.virtual.exception.GlobalExceptionHandler;
import com.loja.virtual.model.TentativaPagamento;
import com.loja.virtual.repository.ClienteRepository;
import com.loja.virtual.repository.PedidoRepository;
import com.loja.virtual.repository.TentativaPagamentoRepository;
import com.loja.virtual.repository.UsuarioRepository;
import com.loja.virtual.service.AuthService;
import com.loja.virtual.service.CheckoutTransacaoService;
import com.loja.virtual.service.JwtService;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class ExcecoesInternasTest {
  @Test
  void falhasInternasNaoSaoMascaradasComoRecursoAusenteOuRegraDeNegocio() throws Exception {
    for (RuntimeException failure :
        new RuntimeException[] {
          new NoSuchElementException("DADO_PRIVADO"),
          new IllegalArgumentException("DADO_PRIVADO"),
          new IllegalStateException("DADO_PRIVADO")
        }) {
      var mvc =
          MockMvcBuilders.standaloneSetup(new FalhaController(failure))
              .setControllerAdvice(new GlobalExceptionHandler())
              .build();
      mvc.perform(get("/falha"))
          .andExpect(status().isInternalServerError())
          .andExpect(jsonPath("$.code").value("INTERNO"))
          .andExpect(jsonPath("$.message").value("Erro interno. Tente novamente mais tarde."));
    }
  }

  @Test
  void fallbackDePersistenciaContinuaSeguro() throws Exception {
    var mvc =
        MockMvcBuilders.standaloneSetup(
                new FalhaController(new jakarta.persistence.EntityNotFoundException("SQL_PRIVADO")))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    mvc.perform(get("/falha"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NAO_ENCONTRADO"))
        .andExpect(jsonPath("$.message").value("Recurso não encontrado."));
  }

  @Test
  void usuarioAusenteDuranteAutenticacaoRetorna401SemReleitura() throws Exception {
    var usuarios = mock(UsuarioRepository.class);
    var authentication = mock(AuthenticationManager.class);
    when(authentication.authenticate(any()))
        .thenThrow(new BadCredentialsException("Credenciais inválidas."));
    var auth =
        new AuthService(
            usuarios,
            mock(ClienteRepository.class),
            mock(PasswordEncoder.class),
            mock(JwtService.class),
            authentication);
    assertThatThrownBy(() -> auth.login(new LoginDTO("user@example.test", "senha-valida")))
        .isInstanceOf(BadCredentialsException.class);
    var mvc =
        MockMvcBuilders.standaloneSetup(new LoginController(auth))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    mvc.perform(get("/login-removido"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("NAO_AUTENTICADO"));
    verifyNoInteractions(usuarios);
  }

  @Test
  void tentativaPersistidaSemPedidoContinuaSendoFalhaDeIntegridade() {
    var tentativas = mock(TentativaPagamentoRepository.class);
    var pedidos = mock(PedidoRepository.class);
    var tentativa = new TentativaPagamento();
    tentativa.setPedidoId(123L);
    when(tentativas.bloquear(1L)).thenReturn(Optional.of(tentativa));
    when(pedidos.bloquear(123L)).thenReturn(Optional.empty());
    var service =
        new CheckoutTransacaoService(
            null,
            null,
            null,
            null,
            null,
            null,
            pedidos,
            tentativas,
            null,
            null,
            new LojaProperties());
    assertThatThrownBy(() -> service.iniciar(1L)).isInstanceOf(IllegalStateException.class);
  }

  @RestController
  @TestComponent
  static class FalhaController {
    private final RuntimeException failure;

    FalhaController(RuntimeException failure) {
      this.failure = failure;
    }

    @GetMapping("/falha")
    public void falhar() {
      throw failure;
    }
  }

  @RestController
  @TestComponent
  static class LoginController {
    private final AuthService service;

    LoginController(AuthService service) {
      this.service = service;
    }

    @GetMapping("/login-removido")
    public void login() {
      service.login(new LoginDTO("user@example.test", "senha-valida"));
    }
  }
}
