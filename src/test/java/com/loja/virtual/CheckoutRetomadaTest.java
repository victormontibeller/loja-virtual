package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;

import com.loja.virtual.repository.CotacaoFreteRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CheckoutRetomadaTest extends LojaTestBase {
  @Autowired CotacaoFreteRepository registrosCotacao;

  @Test
  void retomaMesmoComCotacaoExpiradaEEnderecoRemovidoSemNovaReserva() {
    var comando = quote(a, ea, pronta);
    var chave = UUID.randomUUID().toString();
    var original = checkout.criar(chave, comando);
    long totalPedidos = pedidos.count();
    long totalTentativas = tentativas.count();
    tx.executeWithoutResult(status -> registrosCotacao
        .findByReferenciaAndClienteId(comando.cotacaoId(), a.getCliente().getId()).orElseThrow()
        .setExpiraEm(Instant.now().minusSeconds(60)));
    conta.excluir(ea.getId());

    var retomado = checkout.criar(chave, comando);
    assertThat(retomado.id()).isEqualTo(original.id());
    assertThat(retomado.checkoutUrl()).isEqualTo(original.checkoutUrl());
    assertThat(pedidos.count()).isEqualTo(totalPedidos);
    assertThat(tentativas.count()).isEqualTo(totalTentativas);
    assertThat(skus.findById(pronta.getId()).orElseThrow().getReservado()).isEqualTo(1);

    pagar(original);
    var confirmado = checkout.criar(chave, comando);
    assertThat(confirmado.pagamento()).isEqualTo("APROVADO");
    assertThat(confirmado.reservaAtiva()).isFalse();
    assertThat(confirmado.checkoutUrl()).isNull();
    assertThat(pedidos.count()).isEqualTo(totalPedidos);
    assertThat(skus.findById(pronta.getId()).orElseThrow().getEstoque()).isZero();
  }
}
