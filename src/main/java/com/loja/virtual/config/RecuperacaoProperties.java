package com.loja.virtual.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "loja.recuperacao")
@Getter
@Setter
public class RecuperacaoProperties {
  private String apiKey = "";
  private String remetente = "";
  private String chave = "";
  private String endpoint = "https://api.resend.com/emails";
}
