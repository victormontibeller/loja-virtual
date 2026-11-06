package com.loja.virtual.service;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.dto.*;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.gateway.EmailGateway;
import java.net.URI;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.*;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RecuperacaoSenhaService {
  private final RecuperacaoSenhaTransacaoService transacoes;
  private final LimiteRecuperacaoService limites;
  private final EmailGateway email;
  private final EmailCriptografia criptografia;
  private final LojaProperties loja;
  private final Environment ambiente;

  public void solicitar(RecuperacaoSenhaInput input, String ip) {
    if (!email.configurado() || !criptografia.configurada()) throw indisponivel();
    String frontend = frontendSeguro();
    limitarIp("solicitar-ip", ip, 3600, 20);
    String endereco = input.email().strip().toLowerCase(Locale.ROOT);
    if (!limites.permitir("email", endereco, 3600, 5, 60)) return;
    transacoes.solicitar(endereco, frontend);
  }

  public void redefinir(RedefinicaoSenhaInput input, String ip) {
    limitarIp("redefinir-ip", ip, 900, 30);
    transacoes.redefinir(input);
  }

  private void limitarIp(String escopo, String ip, int janela, int maximo) {
    if (!limites.permitir(escopo, ip == null ? "desconhecido" : ip, janela, maximo, 0)) {
      throw new OperacaoException(429, "LIMITE_RECUPERACAO",
          "Muitas tentativas. Aguarde e tente novamente mais tarde.");
    }
  }

  private String frontendSeguro() {
    try {
      var uri = URI.create(loja.getFrontendUrl());
      boolean https = "https".equalsIgnoreCase(uri.getScheme());
      boolean local = !ambiente.acceptsProfiles(Profiles.of("prod"))
          && "http".equalsIgnoreCase(uri.getScheme())
          && java.util.Set.of("localhost", "127.0.0.1", "[::1]").contains(uri.getHost());
      if ((!https && !local) || uri.getHost() == null || uri.getUserInfo() != null
          || uri.getQuery() != null || uri.getFragment() != null) throw indisponivel();
      return uri.toString().replaceAll("/+$", "");
    } catch (IllegalArgumentException e) {
      throw indisponivel();
    }
  }

  private static OperacaoException indisponivel() {
    return OperacaoException.indisponivel("RECUPERACAO_INDISPONIVEL");
  }
}
