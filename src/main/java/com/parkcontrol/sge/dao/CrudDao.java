package com.parkcontrol.sge.dao;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Operações CRUD comuns às entidades. Todos os métodos lançam
 * {@link PersistenciaException} (ou {@link ViolacaoIntegridadeException}) em caso de erro.
 *
 * @param <T> entidade
 */
public interface CrudDao<T> {

    /** Insere a entidade e devolve a mesma instância com o id gerado preenchido. */
    T inserir(Connection conexao, T entidade);

    /** Atualiza a entidade pelo id. Retorna {@code false} se o id não existir. */
    boolean atualizar(Connection conexao, T entidade);

    /** Exclui pelo id. Retorna {@code false} se o id não existir. */
    boolean excluir(Connection conexao, long id);

    Optional<T> buscarPorId(Connection conexao, long id);

    List<T> listarTodos(Connection conexao);
}
