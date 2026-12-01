package com.parkcontrol.sge.dao;

/**
 * O banco recusou a operação por uma regra de integridade (RNF10): chave única
 * duplicada, chave estrangeira, CHECK ou NOT NULL. {@link #getRestricao()} traz o
 * nome da constraint violada (por exemplo {@code uk_veiculo_placa}), para que o
 * service ou a tela mostrem uma mensagem adequada.
 */
public class ViolacaoIntegridadeException extends PersistenciaException {

    private static final long serialVersionUID = 1L;

    /** Tipo de violação reportada pelo MySQL. */
    public enum Tipo {
        /** Valor repetido em chave única (erro 1062). */
        DUPLICADO,
        /** O registro é referenciado por outra tabela e não pode ser excluído/alterado (erro 1451). */
        REGISTRO_EM_USO,
        /** Referência a um registro que não existe (erro 1452). */
        REFERENCIA_INEXISTENTE,
        /** Restrição CHECK violada (erro 3819). */
        CHECK,
        /** Coluna obrigatória recebeu nulo (erro 1048). */
        NAO_NULO,
        /** Outra violação de integridade (SQLState 23xxx). */
        OUTRO
    }

    private final Tipo tipo;
    private final String restricao;

    public ViolacaoIntegridadeException(String mensagem, Tipo tipo, String restricao, Throwable causa) {
        super(mensagem, causa);
        this.tipo = tipo;
        this.restricao = restricao;
    }

    public Tipo getTipo() {
        return tipo;
    }

    /** Nome da constraint (ou da coluna, no caso de NOT NULL); {@code null} se não identificado. */
    public String getRestricao() {
        return restricao;
    }

    /** A violação foi na constraint com este nome? */
    public boolean isRestricao(String nome) {
        return nome != null && nome.equalsIgnoreCase(restricao);
    }
}
