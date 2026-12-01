package com.parkcontrol.sge.dao;

import com.parkcontrol.sge.model.Dono;

import java.sql.Connection;
import java.util.Optional;

/** Persistência de donos de veículos. A exclusão falha se o dono tiver veículos (FK RESTRICT). */
public interface DonoDao extends CrudDao<Dono> {

    Optional<Dono> buscarPorCpf(Connection conexao, String cpf);
}
