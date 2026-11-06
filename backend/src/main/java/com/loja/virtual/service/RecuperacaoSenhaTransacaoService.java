package com.loja.virtual.service;

import com.loja.virtual.config.RecuperacaoProperties;
import com.loja.virtual.dto.RedefinicaoSenhaInput;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.gateway.EmailGateway;
import com.loja.virtual.model.*;
import com.loja.virtual.model.enums.Role;
import com.loja.virtual.repository.*;
import com.loja.virtual.validation.*;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

@Service
@RequiredArgsConstructor
public class RecuperacaoSenhaTransacaoService {
  private static final SecureRandom RANDOM = new SecureRandom();
  private final UsuarioRepository usuarios;
  private final RecuperacaoSenhaRepository recuperacoes;
  private final EmailPendenteRepository emails;
  private final EmailCriptografia criptografia;
  private final RecuperacaoProperties config;
  private final PasswordEncoder encoder;
  private final Clock clock;

  @Transactional
  public void solicitar(String email, String frontend) {
    // O lock serializa emissão e consumo: uma emissão anterior nunca recebe a versão nova.
    var usuario = usuarios.bloquearPorEmail(email).orElse(null);
    var agora = clock.instant();
    byte[] bytes = new byte[32];
    RANDOM.nextBytes(bytes);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    var r = new RecuperacaoSenha();
    r.setId(UUID.randomUUID());
    r.setUsuarioId(usuario == null ? null : usuario.getId());
    r.setVersaoSessao(usuario == null ? 0 : usuario.getVersaoSessao());
    r.setTokenHash(LimiteRecuperacaoService.hash(token));
    r.setCriadoEm(agora);
    r.setExpiraEm(agora.plusSeconds(1800));
    recuperacoes.save(r);
    String link = frontend + "/redefinir-senha#token=" + token;
    String texto = "Recebemos uma solicitação para redefinir sua senha na Loja 3D.\n\n"
        + "Acesse o link abaixo em até 30 minutos:\n" + link
        + "\n\nSe você não solicitou a alteração, ignore este e-mail. Sua senha permanece igual.";
    String html = "<p>Recebemos uma solicitação para redefinir sua senha na Loja 3D.</p>"
        + "<p><a href=\"" + HtmlUtils.htmlEscape(link) + "\">Redefinir minha senha</a></p>"
        + "<p>O link é válido por 30 minutos e só pode ser utilizado uma vez.</p>"
        + "<p>Se você não solicitou a alteração, ignore este e-mail. Sua senha permanece igual.</p>";
    enfileirar(r.getId(), new EmailGateway.Mensagem(config.getRemetente(), email,
        "Redefina sua senha — Loja 3D", html, texto), r.getExpiraEm());
  }

  @Transactional
  public void redefinir(RedefinicaoSenhaInput input) {
    String token = input.token();
    if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) throw invalida();
    String hash = LimiteRecuperacaoService.hash(token);
    Long usuarioId = recuperacoes.usuarioDoToken(hash).orElseThrow(RecuperacaoSenhaTransacaoService::invalida);
    var usuario = usuarios.bloquear(usuarioId).orElseThrow(RecuperacaoSenhaTransacaoService::invalida);
    var r = recuperacoes.bloquearPorHash(hash).orElseThrow(RecuperacaoSenhaTransacaoService::invalida);
    var agora = clock.instant();
    if (r.getEncerradaEm() != null || !agora.isBefore(r.getExpiraEm())
        || r.getVersaoSessao() != usuario.getVersaoSessao()) throw invalida();
    if (!SenhaBcryptValidator.dentroDoLimite(input.password())) {
      throw new OperacaoException(400, "SENHA_INVALIDA", SenhaBcrypt.MENSAGEM);
    }
    int minimo = usuario.getRole() == Role.ADMIN ? 12 : 10;
    if (input.password() == null || input.password().isBlank() || input.password().length() < minimo) {
      throw new OperacaoException(400, "SENHA_INVALIDA", minimo == 12
          ? "A senha de administrador deve ter pelo menos 12 caracteres."
          : "A senha deve ter pelo menos 10 caracteres.");
    }
    usuario.setPassword(encoder.encode(input.password()));
    usuario.setVersaoSessao(usuario.getVersaoSessao() + 1);
    recuperacoes.encerrarDoUsuario(usuarioId, agora);
    emails.cancelarDoUsuario(usuarioId);
    String texto = "Sua senha da Loja 3D foi alterada. Todas as sessões anteriores foram encerradas. "
        + "Se você não reconhece esta alteração, solicite uma nova recuperação pela loja.";
    enfileirar(null, new EmailGateway.Mensagem(config.getRemetente(), usuario.getUsername(),
        "Sua senha foi alterada — Loja 3D", "<p>" + texto + "</p>", texto), agora.plusSeconds(86400));
  }

  private void enfileirar(UUID recuperacaoId, EmailGateway.Mensagem mensagem, Instant expiraEm) {
    var envio = new EmailPendente();
    envio.setId(UUID.randomUUID());
    envio.setRecuperacaoId(recuperacaoId);
    envio.setExpiraEm(expiraEm);
    envio.setProximaTentativa(clock.instant());
    if (criptografia.configurada()) {
      envio.setEstado("PENDENTE");
      envio.setPayloadCifrado(criptografia.cifrar(mensagem));
    } else {
      // A indisponibilidade de configuração depois da emissão não impede o reset válido.
      envio.setEstado("FALHA");
      envio.setUltimoErro("EMAIL_NAO_CONFIGURADO");
    }
    emails.save(envio);
  }

  private static OperacaoException invalida() {
    return new OperacaoException(400, "RECUPERACAO_INVALIDA",
        "Link de recuperação inválido ou expirado. Solicite um novo link.");
  }
}
