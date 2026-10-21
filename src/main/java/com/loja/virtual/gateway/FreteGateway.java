package com.loja.virtual.gateway;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface FreteGateway {
  boolean configurado();

  List<Opcao> cotar(String cepDestino, List<Volume> volumes, LocalDate postagem);

  record Volume(int pesoGramas, int comprimentoCm, int larguraCm, int alturaCm, int quantidade) {}

  record Opcao(String servico, BigDecimal valor, int prazoDias) {}
}
