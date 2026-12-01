package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.ConfiguracaoDao;
import com.parkcontrol.sge.dao.PersistenciaException;
import com.parkcontrol.sge.model.Configuracao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ConfiguracaoDaoJdbc implements ConfiguracaoDao {

    private static final String SELECT =
            "SELECT capacidade, tarifa_primeira_hora, tarifa_hora_adicional FROM configuracao WHERE id = 1";

    @Override
    public Configuracao obter(Connection conexao) {
        return ler(conexao, SELECT);
    }

    @Override
    public Configuracao obterComBloqueio(Connection conexao) {
        return ler(conexao, SELECT + " FOR UPDATE");
    }

    @Override
    public void atualizar(Connection conexao, Configuracao c) {
        String sql = "UPDATE configuracao SET capacidade = ?, tarifa_primeira_hora = ?, tarifa_hora_adicional = ? WHERE id = 1";
        try (PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setInt(1, c.getCapacidade());
            ps.setBigDecimal(2, c.getTarifaPrimeiraHora());
            ps.setBigDecimal(3, c.getTarifaHoraAdicional());
            if (ps.executeUpdate() != 1) {
                throw semConfiguracao();
            }
        } catch (SQLException e) {
            throw TradutorSql.traduzir("atualizar a configuração", e);
        }
    }

    private static Configuracao ler(Connection conexao, String sql) {
        try (PreparedStatement ps = conexao.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw semConfiguracao();
            }
            return new Configuracao(rs.getInt("capacidade"), rs.getBigDecimal("tarifa_primeira_hora"),
                    rs.getBigDecimal("tarifa_hora_adicional"));
        } catch (SQLException e) {
            throw TradutorSql.traduzir("ler a configuração", e);
        }
    }

    private static PersistenciaException semConfiguracao() {
        return new PersistenciaException("Configuração do estacionamento não encontrada (aplique sql/seed.sql).");
    }
}
