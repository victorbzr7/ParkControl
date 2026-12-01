package com.parkcontrol.sge.dao;

import com.parkcontrol.sge.model.Veiculo;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Persistência de veículos. As consultas devolvem o veículo com o {@code Dono}
 * preenchido. A exclusão falha se o veículo tiver estadias (FK RESTRICT).
 */
public interface VeiculoDao extends CrudDao<Veiculo> {

    /** Busca pela placa normalizada (sem hífen, maiúscula). */
    Optional<Veiculo> buscarPorPlaca(Connection conexao, String placa);

    List<Veiculo> listarPorDono(Connection conexao, long donoId);
}
