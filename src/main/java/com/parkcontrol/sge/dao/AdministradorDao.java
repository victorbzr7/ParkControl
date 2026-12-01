package com.parkcontrol.sge.dao;

import com.parkcontrol.sge.model.Administrador;

import java.sql.Connection;
import java.util.Optional;

/**
 * Persistência de administradores. {@link #atualizar} altera nome, CPF, e-mail e
 * login; a senha muda apenas por {@link #atualizarSenha}. A exclusão falha se o
 * administrador tiver registrado estadias (FK RESTRICT).
 */
public interface AdministradorDao extends CrudDao<Administrador> {

    Optional<Administrador> buscarPorLogin(Connection conexao, String login);

    Optional<Administrador> buscarPorCpf(Connection conexao, String cpf);

    /** Retorna {@code false} se o id não existir. */
    boolean atualizarSenha(Connection conexao, long id, String senhaHash);
}
