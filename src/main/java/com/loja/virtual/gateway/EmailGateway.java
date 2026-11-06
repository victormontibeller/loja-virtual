package com.loja.virtual.gateway;

public interface EmailGateway {
  boolean configurado();

  void enviar(Mensagem mensagem, String chave);

  record Mensagem(
      String remetente, String destinatario, String assunto, String html, String texto) {
    @Override
    public String toString() {
      return "Mensagem[conteudo=protegido]";
    }
  }
}
