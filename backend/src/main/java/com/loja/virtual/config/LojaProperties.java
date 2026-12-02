package com.loja.virtual.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Validated
@Component
@ConfigurationProperties(prefix = "loja")
@Getter
@Setter
public class LojaProperties {
  @Min(1)
  @Max(60)
  private int reservaMinutos = 30;

  private String frontendUrl = "http://localhost:4200";
  private String apiPublicaUrl = "";
  private String mediaDir = "./var/media";
  private List<String> feriados = new ArrayList<>();
  private MercadoPago mercadoPago = new MercadoPago();
  private Correios correios = new Correios();

  @Getter
  @Setter
  public static class MercadoPago {
    private String baseUrl = "https://api.mercadopago.com";
    private String token = "";
    private String webhookSecret = "";
    private String recebedorId = "";
    private boolean liveMode = false;
  }

  @Getter
  @Setter
  public static class Correios {
    private String token = "";
    private String cepOrigem = "";
    private String precoUrl = "https://apihom.correios.com.br/preco/v1";
    private String prazoUrl = "https://apihom.correios.com.br/prazo/v3";
    private List<String> servicos = new ArrayList<>();
  }
}
