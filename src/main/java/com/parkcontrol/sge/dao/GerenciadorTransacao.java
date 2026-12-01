package com.parkcontrol.sge.dao;

/**
 * Abre conexões e controla transações para a camada de serviço.
 * Os DAOs recebem a {@link java.sql.Connection} como parâmetro; quem decide se a
 * operação é transacional é o service, por meio desta interface.
 */
public interface GerenciadorTransacao {

    /** Executa em uma transação: commit se terminar normalmente, rollback se lançar exceção. */
    <T> T emTransacao(TrabalhoBanco<T> trabalho);

    /** Executa em uma conexão com auto-commit (consultas simples). */
    <T> T semTransacao(TrabalhoBanco<T> trabalho);
}
