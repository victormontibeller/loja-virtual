package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.loja.virtual.config.BootstrapConfig;
import com.loja.virtual.dto.LoginDTO;
import com.loja.virtual.dto.RegisterDTO;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.repository.ClienteRepository;
import com.loja.virtual.repository.FamiliaRepository;
import com.loja.virtual.repository.ProdutoRepository;
import com.loja.virtual.repository.SkuRepository;
import com.loja.virtual.repository.UsuarioRepository;
import com.loja.virtual.service.AuthService;
import com.loja.virtual.service.JwtService;
import com.loja.virtual.validation.SenhaBcrypt;
import com.loja.virtual.validation.SenhaBcryptValidator;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

class SenhaBcryptTest {
  @Test
  void calculaBytesUtf8SemTruncarOuNormalizarSenha() {
    assertThat(SenhaBcryptValidator.dentroDoLimite("a".repeat(72))).isTrue();
    assertThat(SenhaBcryptValidator.dentroDoLimite("á".repeat(36))).isTrue();
    assertThat(SenhaBcryptValidator.dentroDoLimite("🔑".repeat(18))).isTrue();
    assertThat(SenhaBcryptValidator.dentroDoLimite("a".repeat(73))).isFalse();
    assertThat(SenhaBcryptValidator.dentroDoLimite("á".repeat(40))).isFalse();
    assertThat(SenhaBcryptValidator.dentroDoLimite("🔑".repeat(19))).isFalse();
  }

  @Test
  void bootstrapTambemRejeitaBytesExcedidosAntesDoEncoder() {
    var usuarios = mock(UsuarioRepository.class);
    var encoder = mock(PasswordEncoder.class);
    var bootstrap = new BootstrapConfig(usuarios, mock(FamiliaRepository.class),
        mock(ProdutoRepository.class), mock(SkuRepository.class), encoder);
    ReflectionTestUtils.setField(bootstrap, "email", "admin@example.test");
    ReflectionTestUtils.setField(bootstrap, "password", "á".repeat(40));
    assertThatThrownBy(() -> bootstrap.run(new DefaultApplicationArguments()))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("72 bytes UTF-8");
    verifyNoInteractions(encoder);
  }

  @Test
  void servicoRejeitaSenhaLongaAntesDeEncoderBancoOuAutenticacao() {
    var users = mock(UsuarioRepository.class);
    var clientes = mock(ClienteRepository.class);
    var encoder = mock(PasswordEncoder.class);
    var jwt = mock(JwtService.class);
    var authentication = mock(AuthenticationManager.class);
    var service = new AuthService(users, clientes, encoder, jwt, authentication);
    String senha = "á".repeat(40);
    assertThatThrownBy(() -> service.register(new RegisterDTO("Comprador", "user@example.test", senha)))
        .isInstanceOf(OperacaoException.class).hasMessage(SenhaBcrypt.MENSAGEM);
    assertThatThrownBy(() -> service.login(new LoginDTO("user@example.test", senha)))
        .isInstanceOf(OperacaoException.class).hasMessage(SenhaBcrypt.MENSAGEM);
    verifyNoInteractions(users, clientes, encoder, jwt, authentication);
  }
}
