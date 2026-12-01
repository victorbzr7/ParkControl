package com.parkcontrol.sge.dao;

/** Falha de acesso ao banco de dados (RNF09). Não verificada, para não poluir as camadas superiores. */
public class PersistenciaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PersistenciaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    public PersistenciaException(String mensagem) {
        super(mensagem);
    }
}
