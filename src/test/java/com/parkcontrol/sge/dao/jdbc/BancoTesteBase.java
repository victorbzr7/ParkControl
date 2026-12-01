package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.model.Dono;
import com.parkcontrol.sge.model.Estadia;
import com.parkcontrol.sge.model.Veiculo;
import com.parkcontrol.sge.util.ValidadorCpf;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Base dos testes de integração: usa o banco de TESTE ({@code db.test.url} /
 * {@code SGE_DB_TEST_URL}) e o limpa antes de cada teste. Para pular estes
 * testes: {@code mvnw test -DexcludedGroups=integracao}.
 */
@Tag("integracao")
public abstract class BancoTesteBase {

    private static final Pattern NOME_BANCO = Pattern.compile("jdbc:mysql://[^/]+/([^?;]+)");

    protected static FabricaConexao fabrica;
    protected Connection conexao;

    private final Random random = new Random();
    private final AtomicInteger sequencia = new AtomicInteger();

    @BeforeAll
    protected static void configurarBanco() {
        ConfiguracaoBanco configuracao = ConfiguracaoBanco.deTeste();
        Matcher m = NOME_BANCO.matcher(configuracao.getUrl());
        if (!m.find() || !m.group(1).endsWith("_test")) {
            throw new IllegalStateException("Por segurança, os testes de integração só rodam em um banco cujo nome "
                    + "termina com _test. URL configurada: " + configuracao.getUrl());
        }
        fabrica = new FabricaConexao(configuracao);
    }

    @BeforeEach
    protected void abrirConexaoELimpar() throws SQLException {
        conexao = fabrica.abrir();
        try (Statement st = conexao.createStatement()) {
            st.executeUpdate("DELETE FROM estadia");
            st.executeUpdate("DELETE FROM veiculo");
            st.executeUpdate("DELETE FROM dono");
            st.executeUpdate("DELETE FROM administrador");
            st.executeUpdate("DELETE FROM configuracao");
            st.executeUpdate("INSERT INTO configuracao (id, capacidade, tarifa_primeira_hora, tarifa_hora_adicional) "
                    + "VALUES (1, 3, 10.00, 5.00)");
        }
    }

    @AfterEach
    protected void fecharConexao() throws SQLException {
        if (conexao != null) {
            conexao.close();
        }
    }

    // ---------- fábricas de dados de teste (sempre únicos) ----------

    protected Administrador novoAdministrador() {
        int n = sequencia.incrementAndGet();
        return new Administrador(null, "Admin " + n, ValidadorCpf.gerar(random), "admin" + n + "@example.com",
                "admin" + n, "hash-" + n);
    }

    protected Administrador administradorSalvo() {
        return new AdministradorDaoJdbc().inserir(conexao, novoAdministrador());
    }

    protected Dono novoDono() {
        int n = sequencia.incrementAndGet();
        return new Dono(null, "Dono " + n, ValidadorCpf.gerar(random), "(85) 90000-" + String.format("%04d", n),
                "dono" + n + "@example.com");
    }

    protected Dono donoSalvo() {
        return new DonoDaoJdbc().inserir(conexao, novoDono());
    }

    protected Veiculo novoVeiculo(Dono dono) {
        int n = sequencia.incrementAndGet();
        return new Veiculo(null, String.format("TST%04d", n), "Modelo " + n, "Marca", "Prata", dono);
    }

    protected Veiculo veiculoSalvo() {
        return new VeiculoDaoJdbc().inserir(conexao, novoVeiculo(donoSalvo()));
    }

    protected Estadia novaEntrada(Veiculo veiculo, Administrador admin, LocalDateTime entrada) {
        Estadia e = new Estadia();
        e.setTicket(String.format("TK%016d", sequencia.incrementAndGet()));
        e.setVeiculo(veiculo);
        e.setEntrada(entrada);
        e.setAdminEntradaId(admin.getId());
        return e;
    }
}
