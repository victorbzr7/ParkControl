package com.parkcontrol.sge.service;

/**
 * Operação recusada por uma regra de negócio. A mensagem é escrita para o
 * usuário final e pode ser exibida diretamente na tela (RNF09).
 */
public class RegraNegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }

    public RegraNegocioException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
