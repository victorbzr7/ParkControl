package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.PersistenciaException;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;

/** Pequenos auxiliares JDBC para colunas que aceitam nulo. */
final class JdbcUtil {

    private JdbcUtil() {
    }

    static void setTextoOuNulo(PreparedStatement ps, int indice, String valor) throws SQLException {
        if (valor == null || valor.isBlank()) {
            ps.setNull(indice, Types.VARCHAR);
        } else {
            ps.setString(indice, valor);
        }
    }

    static void setLongOuNulo(PreparedStatement ps, int indice, Long valor) throws SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.BIGINT);
        } else {
            ps.setLong(indice, valor);
        }
    }

    static void setIntOuNulo(PreparedStatement ps, int indice, Integer valor) throws SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.INTEGER);
        } else {
            ps.setInt(indice, valor);
        }
    }

    static Long getLongOuNulo(ResultSet rs, String coluna) throws SQLException {
        long valor = rs.getLong(coluna);
        return rs.wasNull() ? null : valor;
    }

    static Integer getIntOuNulo(ResultSet rs, String coluna) throws SQLException {
        int valor = rs.getInt(coluna);
        return rs.wasNull() ? null : valor;
    }

    static LocalDateTime getDataHora(ResultSet rs, String coluna) throws SQLException {
        return rs.getObject(coluna, LocalDateTime.class);
    }

    /** Lê o id gerado por um INSERT preparado com {@code RETURN_GENERATED_KEYS}. */
    static long idGerado(PreparedStatement ps) throws SQLException {
        try (ResultSet chaves = ps.getGeneratedKeys()) {
            if (!chaves.next()) {
                throw new PersistenciaException("O banco não devolveu o id gerado.");
            }
            return chaves.getLong(1);
        }
    }

    static long exigirId(Long id, String entidade) {
        if (id == null) {
            throw new IllegalArgumentException(entidade + " sem id.");
        }
        return id;
    }
}
