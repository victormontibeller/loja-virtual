package com.loja.virtual;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.dto.*;
import com.loja.virtual.gateway.*;
import com.loja.virtual.model.*;
import com.loja.virtual.model.enums.*;
import com.loja.virtual.repository.*;
import com.loja.virtual.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(
    classes = LojaVirtualApplication.class,
    properties = {
      "loja.mercado-pago.recebedor-id=receiver-test",
      "loja.mercado-pago.webhook-secret=signature-test-only",
      "loja.conciliacao-ms=3600000"
    })
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(LojaTestBase.Fakes.class)
abstract class LojaTestBase {
  @Autowired MockMvc mvc;
  @Autowired JsonMapper json;
  @Autowired TransactionTemplate tx;
  @Autowired UsuarioRepository usuarios;
  @Autowired ClienteRepository clientes;
  @Autowired EnderecoRepository enderecos;
  @Autowired FamiliaRepository familias;
  @Autowired ProdutoRepository produtos;
  @Autowired SkuRepository skus;
  @Autowired PedidoRepository pedidos;
  @Autowired TentativaPagamentoRepository tentativas;
  @Autowired CotacaoService cotacoes;
  @Autowired CheckoutService checkout;
  @Autowired PedidoService fluxo;
  @Autowired PagamentoTransacaoService pagamento;
  @Autowired PagamentoService pagamentoService;
  @Autowired ContaService conta;
  @Autowired FakePagamento gateway;
  @Autowired JwtService jwt;
  @Autowired WebhookService webhook;
  @Autowired EventoPagamentoRepository eventos;
  Usuario a, b, admin;
  Endereco ea, eb;
  Sku pronta, encomenda;

  @BeforeEach
  void setup() {
    tx.executeWithoutResult(
        s -> {
          String id = UUID.randomUUID().toString();
          a = user("a-" + id, Role.USER);
          b = user("b-" + id, Role.USER);
          admin = user("admin-" + id, Role.ADMIN);
          ea = endereco(a);
          eb = endereco(b);
          var f = new Familia();
          f.setCodigo(id);
          f.setDescricao("Teste");
          familias.save(f);
          var p = new Produto();
          p.setCodigo(id);
          p.setSlug(id);
          p.setNome("Peça de teste");
          p.setDescricao("Peça para testes de integração");
          p.setFamilia(f);
          produtos.save(p);
          pronta = sku(p, id + "-p", Modalidade.PRONTA_ENTREGA);
          encomenda = sku(p, id + "-e", Modalidade.ENCOMENDA);
        });
    auth(a);
  }

  @AfterEach
  void cleanup() {
    SecurityContextHolder.clearContext();
  }

  Usuario user(String name, Role role) {
    var c = new Cliente();
    c.setNome("Comprador teste");
    c.setEmail(name + "@example.test");
    c.setTelefone("11999999999");
    clientes.save(c);
    var u =
        Usuario.builder()
            .username(c.getEmail())
            .password("not-used-in-test")
            .role(role)
            .cliente(c)
            .build();
    usuarios.save(u);
    return u;
  }

  Endereco endereco(Usuario u) {
    var e = new Endereco();
    e.setCliente(u.getCliente());
    e.setLogradouro("Rua Teste");
    e.setNumero("1");
    e.setBairro("Centro");
    e.setCidade("São Paulo");
    e.setEstado("SP");
    e.setCep("01001000");
    e.setStatus(Status.ATIVO);
    e.setTipo(TipoEndereco.ENTREGA);
    return enderecos.save(e);
  }

  Sku sku(Produto p, String code, Modalidade m) {
    var s = new Sku();
    s.setProduto(p);
    s.setCodigo(code);
    s.setMaterial("PLA");
    s.setCor("Azul");
    s.setTamanho("10 cm");
    s.setPreco(new BigDecimal("49.90"));
    s.setModalidade(m);
    s.setEstoque(1);
    s.setLimitePendentes(1);
    s.setLimitePorPedido(5);
    s.setPrazoProducao(m == Modalidade.ENCOMENDA ? 5 : 0);
    s.setPesoGramas(100);
    s.setComprimentoCm(20);
    s.setLarguraCm(15);
    s.setAlturaCm(10);
    return skus.save(s);
  }

  void auth(Usuario u) {
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(u, null, u.getAuthorities()));
  }

  void cpf(Usuario u) {
    tx.executeWithoutResult(
        s -> {
          var c = clientes.findById(u.getCliente().getId()).orElseThrow();
          c.setCpfCnpj(cpfValido(c.getId()));
        });
  }

  static String cpfValido(long id) {
    String value = String.format("%09d", id % 1_000_000_000L);
    for (int length = 9; length < 11; length++) {
      int sum = 0;
      for (int i = 0; i < length; i++) sum += (value.charAt(i) - '0') * (length + 1 - i);
      int digit = 11 - sum % 11;
      value += digit > 9 ? 0 : digit;
    }
    return value;
  }

  CheckoutInput quote(Usuario u, Endereco e, Sku... items) {
    auth(u);
    cpf(u);
    var list = Arrays.stream(items).map(i -> new ItemInput(i.getId(), 1)).toList();
    var q = cotacoes.cotar(new CotacaoInput(e.getId(), list)).getFirst();
    return new CheckoutInput(q.referencia(), e.getId(), list);
  }

  PedidoView comprar(Sku... items) {
    var q = quote(a, ea, items);
    return checkout.criar(UUID.randomUUID().toString(), q);
  }

  PagamentoGateway.Situacao situacao(PedidoView p, String status) {
    var t = tentativas.findByPedidoId(p.id()).orElseThrow();
    return new PagamentoGateway.Situacao(
        t.getExternoId(),
        t.getReferencia(),
        "receiver-test",
        "BRL",
        p.total(),
        p.total(),
        status,
        false);
  }

  void pagar(PedidoView p) {
    var situacao = situacao(p, "processed");
    gateway.situacoes.put(situacao.id(), situacao);
    pagamento.aplicar(situacao);
  }

  @TestConfiguration
  static class Fakes {
    @Bean
    @Primary
    FakePagamento fakePagamento() {
      return new FakePagamento();
    }

    @Bean
    @Primary
    FreteGateway fakeFrete() {
      return new FreteGateway() {
        public boolean configurado() {
          return true;
        }

        public List<Opcao> cotar(String cep, List<Volume> volumes, LocalDate date) {
          return List.of(new Opcao("03220", new BigDecimal("20.00"), 3));
        }
      };
    }
  }

  static class FakePagamento implements PagamentoGateway {
    final Map<String, Situacao> situacoes = new ConcurrentHashMap<>();

    public boolean configurado() {
      return true;
    }

    public Criado criar(Comando c) {
      return new Criado(
          "ORDTST" + c.referencia().replace("-", ""),
          "https://www.mercadopago.com.br/test-checkout");
    }

    public Situacao consultar(String id) {
      return Objects.requireNonNull(situacoes.get(id));
    }

    public void reembolsar(String id, String chave) {
      var s = consultar(id);
      situacoes.put(
          id,
          new Situacao(
              s.id(),
              s.referencia(),
              s.recebedor(),
              s.moeda(),
              s.total(),
              BigDecimal.ZERO,
              "refunded",
              false));
    }
  }
}
