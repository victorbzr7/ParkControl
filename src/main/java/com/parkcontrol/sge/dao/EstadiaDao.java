package com.parkcontrol.sge.dao;

import com.parkcontrol.sge.model.Estadia;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Persistência de estadias. As consultas devolvem a estadia com o veículo e o
 * dono preenchidos. Inserir uma segunda estadia ativa para o mesmo veículo é
 * recusado pelo banco (RN02, constraint {@code uk_estadia_veiculo_ativo}).
 */
public interface EstadiaDao extends CrudDao<Estadia> {

    Optional<Estadia> buscarPorTicket(Connection conexao, String ticket);

    Optional<Estadia> buscarAtivaPorVeiculo(Connection conexao, long veiculoId);

    /** Veículos estacionados agora (RF17), da entrada mais antiga para a mais recente. */
    List<Estadia> listarAtivas(Connection conexao);

    int contarAtivas(Connection conexao);

    /**
     * Encerra a estadia somente se ela ainda estiver ativa (RN03).
     * Retorna {@code false} se não existir estadia ativa com esse id.
     */
    boolean registrarSaida(Connection conexao, long estadiaId, LocalDateTime saida,
                           int tempoTotalMinutos, BigDecimal valorCobrado, long adminSaidaId);
}
