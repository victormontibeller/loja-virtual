package com.loja.virtual.service;

import com.loja.virtual.dto.*;
import com.loja.virtual.exception.EntityDuplicatedException;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.model.*;
import com.loja.virtual.model.enums.Role;
import com.loja.virtual.repository.*;
import com.loja.virtual.validation.SenhaBcrypt;
import com.loja.virtual.validation.SenhaBcryptValidator;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
  private final UsuarioRepository users;
  private final ClienteRepository clientes;
  private final PasswordEncoder encoder;
  private final JwtService jwt;
  private final AuthenticationManager authentication;

  @Transactional
  public TokenDTO register(RegisterDTO dto) {
    validarSenha(dto.password());
    String email = dto.email().strip().toLowerCase(Locale.ROOT);
    if (users.existsByUsername(email)) throw new EntityDuplicatedException();
    Cliente c = new Cliente();
    c.setNome(dto.nome().strip());
    c.setEmail(email);
    clientes.save(c);
    Usuario u =
        users.save(
            Usuario.builder()
                .username(email)
                .password(encoder.encode(dto.password()))
                .role(Role.USER)
                .cliente(c)
                .build());
    return token(u);
  }

  @Transactional(readOnly = true)
  public TokenDTO login(LoginDTO dto) {
    validarSenha(dto.password());
    String email = dto.email().strip().toLowerCase(Locale.ROOT);
    var autenticado = authentication.authenticate(
        new UsernamePasswordAuthenticationToken(email, dto.password()));
    // A versão pertence ao mesmo principal cuja senha foi validada. Uma releitura aqui
    // poderia emitir a versão nova depois de autenticar a senha anterior a um reset.
    return token((Usuario) autenticado.getPrincipal());
  }

  private static void validarSenha(String senha) {
    if (!SenhaBcryptValidator.dentroDoLimite(senha)) {
      throw new OperacaoException(400, "SENHA_INVALIDA", SenhaBcrypt.MENSAGEM);
    }
  }

  private TokenDTO token(Usuario u) {
    return new TokenDTO(
        jwt.generateToken(u),
        "Bearer",
        jwt.getExpiration() / 1000,
        u.getRole().name(),
        u.getCliente() == null ? null : u.getCliente().getId());
  }
}
