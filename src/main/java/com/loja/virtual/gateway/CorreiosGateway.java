package com.loja.virtual.gateway;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.exception.OperacaoException;
import java.math.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CorreiosGateway implements FreteGateway {
  private final LojaProperties properties;
  private final ProvedorHttp http;

  public boolean configurado() {
    var c = properties.getCorreios();
    return !c.getToken().isBlank()
        && c.getCepOrigem().matches("[0-9]{8}")
        && !c.getServicos().isEmpty();
  }

  public List<Opcao> cotar(String destino, List<Volume> volumes, LocalDate postagem) {
    if (!configurado()) throw OperacaoException.indisponivel("FRETE_NAO_CONFIGURADO");
    if (destino == null || !destino.matches("[0-9]{8}"))
      throw OperacaoException.invalida("O CEP de destino deve conter 8 dígitos.");
    var c = properties.getCorreios();
    var result = new ArrayList<Opcao>();
    for (String servico : c.getServicos()) {
      if (!servico.matches("[0-9]{5}"))
        throw OperacaoException.indisponivel("FRETE_NAO_CONFIGURADO");
      try {
        BigDecimal valor = BigDecimal.ZERO;
        String common = "?cepOrigem=" + c.getCepOrigem() + "&cepDestino=" + destino;
        for (var v : volumes) {
          String query =
              common
                  + "&psObjeto="
                  + v.pesoGramas()
                  + "&tpObjeto=2&comprimento="
                  + v.comprimentoCm()
                  + "&largura="
                  + v.larguraCm()
                  + "&altura="
                  + v.alturaCm()
                  + "&dtEvento="
                  + postagem.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
          var n =
              http.executar(
                  "GET",
                  c.getPrecoUrl() + "/nacional/" + servico + query,
                  c.getToken(),
                  null,
                  null);
          if (n.has("txErro") || !n.has("pcFinal"))
            throw OperacaoException.indisponivel("RESPOSTA_FRETE_INVALIDA");
          BigDecimal unit =
              new BigDecimal(
                  n.path("pcFinal").asText().contains(",")
                      ? n.path("pcFinal").asText().replace(".", "").replace(",", ".")
                      : n.path("pcFinal").asText());
          if (unit.signum() < 0) throw OperacaoException.indisponivel("RESPOSTA_FRETE_INVALIDA");
          valor = valor.add(unit.multiply(BigDecimal.valueOf(v.quantidade())));
        }
        var prazo =
            http.executar(
                "GET",
                c.getPrazoUrl()
                    + "/nacional/"
                    + servico
                    + common
                    + "&dtPostagem="
                    + postagem.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")),
                c.getToken(),
                null,
                null);
        int dias = prazo.path("prazoEntrega").asInt(-1);
        if (prazo.has("txErro") || dias < 0)
          throw OperacaoException.indisponivel("RESPOSTA_FRETE_INVALIDA");
        result.add(new Opcao(servico, valor.setScale(2, RoundingMode.UNNECESSARY), dias));
      } catch (OperacaoException | IllegalArgumentException e) {
        /* A failed service is not offered; never substitute zero freight. */
      }
    }
    if (result.isEmpty()) throw OperacaoException.indisponivel("FRETE_INDISPONIVEL");
    return result;
  }
}
