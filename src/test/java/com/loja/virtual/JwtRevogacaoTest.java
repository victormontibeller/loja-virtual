package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.loja.virtual.dto.LoginDTO;
import com.loja.virtual.model.Usuario;
import com.loja.virtual.model.enums.Role;
import com.loja.virtual.repository.ClienteRepository;
import com.loja.virtual.repository.UsuarioRepository;
import com.loja.virtual.service.AuthService;
import com.loja.virtual.service.JwtService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class JwtRevogacaoTest {
  private static final String SEGREDO_TESTE = "0".repeat(64);
  private static final SecretKey CHAVE_TESTE =
      Keys.hmacShaKeyFor(HexFormat.of().parseHex(SEGREDO_TESTE));
  private JwtService jwt;

  @BeforeEach
  void configurarJwtReal() {
    jwt = new JwtService();
    ReflectionTestUtils.setField(jwt, "secret", SEGREDO_TESTE);
    ReflectionTestUtils.setField(jwt, "expiration", 3_600_000L);
  }

  @Test
  void tokenNovoCarregaAVersaoDoPrincipalEValidaSomenteNaMesmaVersao() {
    var usuario = admin(7);

    String token = jwt.generateToken(usuario);

    var claims = Jwts.parser().verifyWith(CHAVE_TESTE).build().parseSignedClaims(token).getPayload();
    assertThat(((Number) claims.get("sv")).longValue()).isEqualTo(7);
    assertThat(claims.getSubject()).isEqualTo(usuario.getUsername());
    assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
    assertThat(jwt.isTokenValid(token, usuario)).isTrue();
    assertThat(jwt.isTokenValid(token, admin(8))).isFalse();
    assertThat(jwt.isTokenValid(token, admin(6))).isFalse();
  }

  @Test
  void tokenLegadoSemVersaoSoEValidoEnquantoAContaEstaNaVersaoZero() {
    var usuario = admin(0);
    String legado =
        Jwts.builder()
            .subject(usuario.getUsername())
            .claim("role", "ADMIN")
            .issuedAt(Date.from(Instant.now()))
            .expiration(Date.from(Instant.now().plusSeconds(3600)))
            .signWith(CHAVE_TESTE)
            .compact();

    assertThat(jwt.isTokenValid(legado, usuario)).isTrue();
    assertThat(jwt.isTokenValid(legado, admin(1))).isFalse();
    assertThat(jwt.isTokenValid(legado, admin(2))).isFalse();
  }

  @Test
  void loginConcorrenteNaoReleUsuarioNemEmiteVersaoNovaComSenhaAntiga() {
    var principalAutenticado = admin(3);
    var usuarioAposRecuperacao = admin(4);
    var usuarios = mock(UsuarioRepository.class);
    var clientes = mock(ClienteRepository.class);
    var encoder = mock(PasswordEncoder.class);
    var authentication = mock(AuthenticationManager.class);
    // Simula o reset já confirmado no banco depois da validação da senha antiga.
    when(usuarios.findByUsername(principalAutenticado.getUsername()))
        .thenReturn(Optional.of(usuarioAposRecuperacao));
    when(authentication.authenticate(any(Authentication.class)))
        .thenReturn(
            new UsernamePasswordAuthenticationToken(
                principalAutenticado, null, principalAutenticado.getAuthorities()));
    var service = new AuthService(usuarios, clientes, encoder, jwt, authentication);

    var resposta = service.login(new LoginDTO(" ADMIN@EXAMPLE.TEST ", "senha-anterior"));

    var requisicao = ArgumentCaptor.forClass(Authentication.class);
    verify(authentication).authenticate(requisicao.capture());
    assertThat(requisicao.getValue().getPrincipal()).isEqualTo("admin@example.test");
    assertThat(requisicao.getValue().getCredentials()).isEqualTo("senha-anterior");
    assertThat(resposta.role()).isEqualTo("ADMIN");
    assertThat(resposta.clienteId()).isNull();
    assertThat(jwt.isTokenValid(resposta.accessToken(), principalAutenticado)).isTrue();
    assertThat(jwt.isTokenValid(resposta.accessToken(), usuarioAposRecuperacao)).isFalse();
    verifyNoInteractions(usuarios, clientes, encoder);
  }

  private static Usuario admin(long versao) {
    return Usuario.builder()
        .id(1L)
        .username("admin@example.test")
        .password("hash-nao-utilizado-neste-teste")
        .role(Role.ADMIN)
        .cliente(null)
        .versaoSessao(versao)
        .build();
  }
}
