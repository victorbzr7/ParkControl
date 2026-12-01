package com.parkcontrol.sge.dao;

import com.parkcontrol.sge.model.Configuracao;

import java.sql.Connection;

/** Acesso à linha única de configuração (capacidade e tarifas). */
public interface ConfiguracaoDao {

    /** Lança {@link PersistenciaException} se a configuração não existir (seed não aplicado). */
    Configuracao obter(Connection conexao);

    /**
     * Lê a configuração com {@code SELECT ... FOR UPDATE}. Dentro de uma transação,
     * serializa operações concorrentes que dependem dela (por exemplo, a checagem
     * de capacidade na entrada).
     */
    Configuracao obterComBloqueio(Connection conexao);

    void atualizar(Connection conexao, Configuracao configuracao);
}
