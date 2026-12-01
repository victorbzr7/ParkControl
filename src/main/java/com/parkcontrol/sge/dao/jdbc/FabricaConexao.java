package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.PersistenciaException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Abre conexões JDBC com o MySQL a partir de uma {@link ConfiguracaoBanco}. */
public class FabricaConexao {

    private final ConfiguracaoBanco configuracao;

    public FabricaConexao(ConfiguracaoBanco configuracao) {
        this.configuracao = configuracao;
    }

    /** Abre uma nova conexão; quem chama é responsável por fechá-la. */
    public Connection abrir() {
        Properties props = new Properties();
        props.setProperty("user", configuracao.getUsuario());
        props.setProperty("password", configuracao.getSenha());
        // Sem timeout, um servidor inacessível deixaria a tela esperando indefinidamente.
        props.setProperty("connectTimeout", "5000");
        try {
            return DriverManager.getConnection(configuracao.getUrl(), props);
        } catch (SQLException e) {
            throw new PersistenciaException("Não foi possível conectar ao banco de dados ("
                    + configuracao.getUrl() + "). Verifique se o MySQL está em execução e as credenciais.", e);
        }
    }

    public ConfiguracaoBanco getConfiguracao() {
        return configuracao;
    }
}
