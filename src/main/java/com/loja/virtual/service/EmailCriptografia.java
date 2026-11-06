package com.loja.virtual.service;

import com.loja.virtual.config.RecuperacaoProperties;
import com.loja.virtual.gateway.EmailEnvioException;
import com.loja.virtual.gateway.EmailGateway.Mensagem;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class EmailCriptografia {
  private static final byte VERSAO = 1;
  private static final int NONCE_BYTES = 12;
  private static final int TAG_BITS = 128;
  private static final byte[] CONTEXTO = "loja-3d/email-recuperacao/v1".getBytes(StandardCharsets.UTF_8);
  private final RecuperacaoProperties properties;
  private final JsonMapper json;
  private final SecureRandom random = new SecureRandom();

  public boolean configurada() {
    return properties.getChave() != null && properties.getChave().matches("[a-fA-F0-9]{64}");
  }

  public String cifrar(Mensagem mensagem) {
    verificarConfiguracao();
    if (mensagem == null) throw falha();
    byte[] claro = null;
    try {
      byte[] nonce = new byte[NONCE_BYTES];
      random.nextBytes(nonce);
      var cipher = cipher(Cipher.ENCRYPT_MODE, nonce);
      claro = json.writeValueAsBytes(mensagem);
      byte[] cifrado = cipher.doFinal(claro);
      byte[] envelope = new byte[1 + NONCE_BYTES + cifrado.length];
      envelope[0] = VERSAO;
      System.arraycopy(nonce, 0, envelope, 1, NONCE_BYTES);
      System.arraycopy(cifrado, 0, envelope, 1 + NONCE_BYTES, cifrado.length);
      return Base64.getEncoder().encodeToString(envelope);
    } catch (GeneralSecurityException | RuntimeException e) {
      throw falha();
    } finally {
      if (claro != null) Arrays.fill(claro, (byte) 0);
    }
  }

  public Mensagem decifrar(String conteudo) {
    verificarConfiguracao();
    byte[] claro = null;
    try {
      byte[] envelope = Base64.getDecoder().decode(conteudo);
      if (envelope.length <= 1 + NONCE_BYTES + TAG_BITS / 8 || envelope[0] != VERSAO)
        throw falha();
      var cipher = cipher(Cipher.DECRYPT_MODE, Arrays.copyOfRange(envelope, 1, 1 + NONCE_BYTES));
      claro = cipher.doFinal(envelope, 1 + NONCE_BYTES, envelope.length - 1 - NONCE_BYTES);
      return json.readValue(claro, Mensagem.class);
    } catch (GeneralSecurityException | RuntimeException e) {
      throw falha();
    } finally {
      if (claro != null) Arrays.fill(claro, (byte) 0);
    }
  }

  private Cipher cipher(int modo, byte[] nonce) throws GeneralSecurityException {
    byte[] chave = HexFormat.of().parseHex(properties.getChave());
    try {
      var cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(modo, new SecretKeySpec(chave, "AES"), new GCMParameterSpec(TAG_BITS, nonce));
      cipher.updateAAD(CONTEXTO);
      return cipher;
    } finally {
      Arrays.fill(chave, (byte) 0);
    }
  }

  private void verificarConfiguracao() {
    if (!configurada())
      throw new EmailEnvioException("EMAIL_CRIPTOGRAFIA_NAO_CONFIGURADA", false, 0);
  }

  private static EmailEnvioException falha() {
    return new EmailEnvioException("EMAIL_CONTEUDO_INVALIDO", false, 0);
  }
}
