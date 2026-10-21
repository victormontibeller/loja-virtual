package com.loja.virtual.config;

import com.loja.virtual.model.*;
import com.loja.virtual.model.enums.*;
import com.loja.virtual.repository.*;
import com.loja.virtual.validation.SenhaBcryptValidator;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class BootstrapConfig implements ApplicationRunner {
  private final UsuarioRepository usuarios;
  private final FamiliaRepository familias;
  private final ProdutoRepository produtos;
  private final SkuRepository skus;
  private final PasswordEncoder encoder;

  @Value("${ADMIN_EMAIL:}")
  private String email;

  @Value("${ADMIN_PASSWORD:}")
  private String password;

  @Value("${DEMO_SEED:false}")
  private boolean demo;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (!email.isBlank()
        && !password.isBlank()
        && !usuarios.existsByUsername(email.toLowerCase())) {
      if (password.length() < 12 || password.length() > 72
          || !SenhaBcryptValidator.dentroDoLimite(password))
        throw new IllegalArgumentException(
            "Senha de bootstrap deve ter 12 a 72 caracteres e no máximo 72 bytes UTF-8.");
      usuarios.save(
          Usuario.builder()
              .username(email.toLowerCase())
              .password(encoder.encode(password))
              .role(Role.ADMIN)
              .build());
    }
    if (!demo || produtos.existsByCodigo("DEMO-ORGANIZADOR")) return;
    var f = new Familia();
    f.setCodigo("DEMO-CASA");
    f.setDescricao("Casa & organização");
    familias.save(f);
    String[] nomes = {"Organizador modular", "Vaso geométrico", "Suporte para fones"};
    String[] slugs = {"organizador-modular", "vaso-geometrico", "suporte-fones"};
    for (int i = 0; i < nomes.length; i++) {
      var p = new Produto();
      p.setCodigo(i == 0 ? "DEMO-ORGANIZADOR" : "DEMO-" + i);
      p.setSlug(slugs[i]);
      p.setNome(nomes[i]);
      p.setDescricao(
          "Produto demonstrativo de impressão 3D. Imagens ilustrativas. Peça com textura em"
              + " camadas, pensada para seu dia a dia.");
      p.setCuidados("Limpar com pano úmido. Não expor ao sol ou calor intenso.");
      p.setAcabamento("Textura de impressão 3D");
      p.setFamilia(f);
      produtos.save(p);
      for (int v = 0; v < 2; v++) {
        var s = new Sku();
        s.setProduto(p);
        s.setCodigo("DEMO-" + i + "-" + v);
        s.setMaterial("PLA");
        s.setCor(v == 0 ? "Grafite" : "Azul");
        s.setTamanho("12 × 12 × 10 cm");
        s.setPreco(new BigDecimal(i == 0 ? "49.90" : i == 1 ? "69.90" : "89.90"));
        s.setModalidade(v == 0 ? Modalidade.PRONTA_ENTREGA : Modalidade.ENCOMENDA);
        s.setEstoque(v == 0 ? 10 : 0);
        s.setLimitePendentes(20);
        s.setLimitePorPedido(5);
        s.setPrazoProducao(v == 0 ? 0 : 5);
        s.setPesoGramas(250);
        s.setComprimentoCm(18);
        s.setLarguraCm(18);
        s.setAlturaCm(15);
        skus.save(s);
      }
    }
  }
}
