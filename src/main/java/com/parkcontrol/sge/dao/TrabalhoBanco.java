package com.parkcontrol.sge.dao;

import java.sql.Connection;

/** Trecho de código executado com uma conexão aberta (dentro ou fora de transação). */
@FunctionalInterface
public interface TrabalhoBanco<T> {

    T executar(Connection conexao);
}
