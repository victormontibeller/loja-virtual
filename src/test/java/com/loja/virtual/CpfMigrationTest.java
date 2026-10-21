package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Schemas isolados, criados e removidos pelo próprio teste; nunca limpa o banco compartilhado. */
@SpringBootTest(
    properties = {
      "loja.mercado-pago.recebedor-id=receiver-test",
      "loja.mercado-pago.webhook-secret=signature-test-only",
      "loja.conciliacao-ms=3600000"
    })
@ActiveProfiles("test")
@Import(LojaFluxosTest.Fakes.class)
class CpfMigrationTest {
  @Autowired DataSource dataSource;

  @Test
  void migraMascaraSemModificarVinculosEImpedeNovaMascaraNoBanco() throws Exception {
    try (var schema = new SchemaTemporario()) {
      String cpf = IdentidadeRegressaoTest.cpfValido(812_345_678L);
      schema.inserir(IdentidadeRegressaoTest.mascarar(cpf));
      schema.inserir(null);
      schema.inserir("");
      schema.migrar("5");
      assertThat(schema.cpfs()).containsExactly(cpf, null, null);
      assertThatThrownBy(() -> schema.inserir(IdentidadeRegressaoTest.mascarar(cpf)))
          .isInstanceOf(SQLException.class).satisfies(e -> assertThat(((SQLException) e).getSQLState()).isEqualTo("23514"));
      assertThatThrownBy(() -> schema.inserir(cpf))
          .isInstanceOf(SQLException.class).satisfies(e -> assertThat(((SQLException) e).getSQLState()).isEqualTo("23505"));
      assertThat(schema.cpfs()).containsExactly(cpf, null, null);
    }
  }

  @Test
  void colisaoDeMascaraInterrompeMigrationSemApagarMesclarOuNormalizarParcialmente() throws Exception {
    try (var schema = new SchemaTemporario()) {
      String cpf = IdentidadeRegressaoTest.cpfValido(812_345_678L);
      String mascara = IdentidadeRegressaoTest.mascarar(cpf);
      schema.inserir(mascara);
      schema.inserir(cpf);
      assertThatThrownBy(() -> schema.migrar("5"))
          .isInstanceOf(FlywayException.class)
          .hasStackTraceContaining("CPF_MIGRACAO_COLISAO")
          .satisfies(e -> assertThat(e.getMessage()).doesNotContain(cpf, mascara));
      assertThat(schema.cpfs()).containsExactly(mascara, cpf);
      assertThat(schema.v5Aplicada()).isFalse();
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"11111111111", "12345678900", "documento-invalido"})
  void documentoInvalidoInterrompeMigrationSemModificarDados(String invalido) throws Exception {
    try (var schema = new SchemaTemporario()) {
      String mascara = IdentidadeRegressaoTest.mascarar(IdentidadeRegressaoTest.cpfValido(812_345_678L));
      schema.inserir(mascara);
      schema.inserir(invalido);
      assertThatThrownBy(() -> schema.migrar("5"))
          .isInstanceOf(FlywayException.class)
          .hasStackTraceContaining("CPF_MIGRACAO_INVALIDO")
          .satisfies(e -> assertThat(e.getMessage()).doesNotContain(invalido, mascara));
      assertThat(schema.cpfs()).containsExactly(mascara, invalido);
      assertThat(schema.v5Aplicada()).isFalse();
    }
  }

  private final class SchemaTemporario implements AutoCloseable {
    private final String nome = "cpf_regressao_" + UUID.randomUUID().toString().replace("-", "");

    SchemaTemporario() {
      migrar("3");
    }

    void migrar(String versao) {
      Flyway.configure().dataSource(dataSource).defaultSchema(nome).schemas(nome)
          .locations("classpath:db/migration").cleanDisabled(true).target(versao).load().migrate();
    }

    void inserir(String cpf) throws SQLException {
      try (Connection connection = dataSource.getConnection();
          PreparedStatement statement = connection.prepareStatement(
              "INSERT INTO " + nome + ".clientes (nome, cpf_cnpj, email, data_cadastro, status) VALUES (?, ?, ?, CURRENT_DATE, 'ATIVO')")) {
        statement.setString(1, "Comprador teste");
        statement.setString(2, cpf);
        statement.setString(3, UUID.randomUUID() + "@example.test");
        statement.executeUpdate();
      }
    }

    List<String> cpfs() throws SQLException {
      try (var connection = dataSource.getConnection();
          var statement = connection.createStatement();
          var result = statement.executeQuery("SELECT cpf_cnpj FROM " + nome + ".clientes ORDER BY id")) {
        var cpfs = new ArrayList<String>();
        while (result.next()) cpfs.add(result.getString(1));
        return cpfs;
      }
    }

    boolean v5Aplicada() throws SQLException {
      try (var connection = dataSource.getConnection();
          var statement = connection.createStatement();
          var result = statement.executeQuery("SELECT count(*) FROM " + nome + ".flyway_schema_history WHERE version = '5'")) {
        result.next();
        return result.getInt(1) > 0;
      }
    }

    @Override
    public void close() throws SQLException {
      try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
        statement.execute("DROP SCHEMA " + nome + " CASCADE");
      }
    }
  }
}
