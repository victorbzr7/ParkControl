package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.PersistenciaException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Abre conexões JDBC com o MySQL a partir de uma {@link ConfiguracaoBanco}. */
public class FabricaConexao {

    private final ConfiguracaoBanco configuracao;

    public FabricaConexao(ConfiguracaoBanco configuracao) {
        this.configuracao = configuracao;
    }

    /** Abre uma nova conexão; quem chama é responsável por fechá-la. */
    public Connection abrir() {
        try {
            return DriverManager.getConnection(configuracao.getUrl(), configuracao.getUsuario(), configuracao.getSenha());
        } catch (SQLException e) {
            throw new PersistenciaException("Não foi possível conectar ao banco de dados ("
                    + configuracao.getUrl() + "). Verifique se o MySQL está em execução e as credenciais.", e);
        }
    }

    public ConfiguracaoBanco getConfiguracao() {
        return configuracao;
    }
}
