package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.GerenciadorTransacao;
import com.parkcontrol.sge.dao.PersistenciaException;
import com.parkcontrol.sge.dao.TrabalhoBanco;

import java.sql.Connection;
import java.sql.SQLException;

/** Implementação JDBC: uma conexão nova por chamada, fechada ao final. */
public class GerenciadorTransacaoJdbc implements GerenciadorTransacao {

    private final FabricaConexao fabrica;

    public GerenciadorTransacaoJdbc(FabricaConexao fabrica) {
        this.fabrica = fabrica;
    }

    @Override
    public <T> T emTransacao(TrabalhoBanco<T> trabalho) {
        try (Connection conexao = fabrica.abrir()) {
            conexao.setAutoCommit(false);
            try {
                T resultado = trabalho.executar(conexao);
                conexao.commit();
                return resultado;
            } catch (RuntimeException | Error e) {
                desfazer(conexao, e);
                throw e;
            }
        } catch (SQLException e) {
            throw TradutorSql.traduzir("controlar a transação", e);
        }
    }

    @Override
    public <T> T semTransacao(TrabalhoBanco<T> trabalho) {
        try (Connection conexao = fabrica.abrir()) {
            return trabalho.executar(conexao);
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao fechar a conexão com o banco.", e);
        }
    }

    private static void desfazer(Connection conexao, Throwable original) {
        try {
            conexao.rollback();
        } catch (SQLException e) {
            original.addSuppressed(e);
        }
    }
}
