package com.loja.virtual;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Migra somente um schema efêmero próprio; nunca limpa ou recria o banco de testes. */
@SpringBootTest(
    properties = {
      "loja.mercado-pago.recebedor-id=receiver-test",
      "loja.mercado-pago.webhook-secret=signature-test-only",
      "loja.conciliacao-ms=3600000"
    })
@ActiveProfiles("test")
@Import(LojaFluxosTest.Fakes.class)
class RecuperacaoMigrationTest {
  @Autowired DataSource dataSource;

  @Test
  void v6PreservaAdministradorLegadoEAdicionaRecuperacaoSemReset() throws Exception {
    try (var schema = new SchemaTemporario()) {
      schema.inserirAdministradorLegado();
      var antes = schema.usuario();
      assertThat(antes.clienteId()).isNull();
      assertThat(schema.versoesAplicadas()).containsExactly("1", "2", "3", "4", "5");

      assertThat(schema.migrar("6")).isEqualTo(1);

      assertThat(schema.usuario()).isEqualTo(antes);
      assertThat(schema.versaoSessao()).isZero();
      assertThat(schema.versoesAplicadas()).containsExactly("1", "2", "3", "4", "5", "6");
      assertThat(schema.tabelasRecuperacao())
          .containsExactly("emails_pendentes", "limites_recuperacao", "recuperacoes_senha");
      for (String tabela : List.of("emails_pendentes", "limites_recuperacao", "recuperacoes_senha")) {
        assertThat(schema.quantidade(tabela)).as("nova tabela %s", tabela).isZero();
      }

      assertThat(schema.migrar("6")).as("reexecução conserva o histórico").isZero();
      assertThat(schema.usuario()).isEqualTo(antes);
      assertThat(schema.versaoSessao()).isZero();
      assertThat(schema.quantidade("usuarios")).isEqualTo(1);
    }
  }

  private final class SchemaTemporario implements AutoCloseable {
    private final String nome =
        "recuperacao_regressao_" + UUID.randomUUID().toString().replace("-", "");

    SchemaTemporario() throws SQLException {
      try {
        migrar("5");
      } catch (RuntimeException e) {
        try {
          close();
        } catch (SQLException cleanup) {
          e.addSuppressed(cleanup);
        }
        throw e;
      }
    }

    int migrar(String versao) {
      return Flyway.configure().dataSource(dataSource).defaultSchema(nome).schemas(nome)
          .locations("classpath:db/migration").cleanDisabled(true).target(versao)
          .load().migrate().migrationsExecuted;
    }

    void inserirAdministradorLegado() throws SQLException {
      try (var connection = dataSource.getConnection();
          var statement = connection.prepareStatement(
              "insert into " + nome + ".usuarios (username,password,role,cliente_id) values (?,?,?,null)")) {
        statement.setString(1, "admin-legado@example.test");
        statement.setString(2, "hash-legado-ficticio-preservado");
        statement.setString(3, "ADMIN");
        assertThat(statement.executeUpdate()).isEqualTo(1);
      }
    }

    UsuarioLegado usuario() throws SQLException {
      try (var connection = dataSource.getConnection();
          var statement = connection.createStatement();
          var result = statement.executeQuery(
              "select id,username,password,role,cliente_id from " + nome + ".usuarios")) {
        assertThat(result.next()).isTrue();
        var usuario = new UsuarioLegado(result.getLong(1), result.getString(2), result.getString(3),
            result.getString(4), result.getObject(5, Long.class));
        assertThat(result.next()).isFalse();
        return usuario;
      }
    }

    long versaoSessao() throws SQLException {
      try (var connection = dataSource.getConnection();
          var statement = connection.createStatement();
          var result = statement.executeQuery("select versao_sessao from " + nome + ".usuarios")) {
        assertThat(result.next()).isTrue();
        long versao = result.getLong(1);
        assertThat(result.wasNull()).isFalse();
        return versao;
      }
    }

    List<String> versoesAplicadas() throws SQLException {
      try (var connection = dataSource.getConnection();
          var statement = connection.createStatement();
          var result = statement.executeQuery("select version from " + nome
              + ".flyway_schema_history where success and version is not null order by installed_rank")) {
        var versoes = new ArrayList<String>();
        while (result.next()) versoes.add(result.getString(1));
        return versoes;
      }
    }

    List<String> tabelasRecuperacao() throws SQLException {
      try (var connection = dataSource.getConnection();
          var statement = connection.prepareStatement("""
              select table_name from information_schema.tables where table_schema = ?
              and table_name in ('recuperacoes_senha','emails_pendentes','limites_recuperacao')
              order by table_name
              """)) {
        statement.setString(1, nome);
        try (var result = statement.executeQuery()) {
          var tabelas = new ArrayList<String>();
          while (result.next()) tabelas.add(result.getString(1));
          return tabelas;
        }
      }
    }

    long quantidade(String tabela) throws SQLException {
      if (!List.of("usuarios", "emails_pendentes", "limites_recuperacao", "recuperacoes_senha")
          .contains(tabela)) throw new IllegalArgumentException("Tabela fora da fixture.");
      try (var connection = dataSource.getConnection();
          var statement = connection.createStatement();
          var result = statement.executeQuery("select count(*) from " + nome + "." + tabela)) {
        result.next();
        return result.getLong(1);
      }
    }

    @Override
    public void close() throws SQLException {
      try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
        statement.execute("drop schema if exists " + nome + " cascade");
      }
    }
  }

  private record UsuarioLegado(long id, String username, String password, String role, Long clienteId) {}
}
