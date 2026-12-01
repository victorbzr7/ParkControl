package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.PersistenciaException;
import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.dao.ViolacaoIntegridadeException.Tipo;

import java.sql.SQLException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Converte {@link SQLException} do MySQL nas exceções da camada de persistência. */
final class TradutorSql {

    private static final List<Pattern> PADROES_RESTRICAO = List.of(
            Pattern.compile("for key '(?:\\w+\\.)?(\\w+)'"),     // 1062 duplicado
            Pattern.compile("CONSTRAINT `(\\w+)`"),               // 1451 / 1452 chave estrangeira
            Pattern.compile("[Cc]heck constraint '(\\w+)'"),      // 3819 CHECK
            Pattern.compile("Column '(\\w+)' cannot be null"));   // 1048 NOT NULL

    private TradutorSql() {
    }

    static PersistenciaException traduzir(String operacao, SQLException e) {
        Tipo tipo = tipoIntegridade(e);
        if (tipo != null) {
            return new ViolacaoIntegridadeException(
                    "Operação recusada pelo banco ao " + operacao + ": regra de integridade violada.",
                    tipo, restricao(e.getMessage()), e);
        }
        return new PersistenciaException("Erro no banco de dados ao " + operacao + ".", e);
    }

    private static Tipo tipoIntegridade(SQLException e) {
        switch (e.getErrorCode()) {
            case 1062: return Tipo.DUPLICADO;
            case 1451: return Tipo.REGISTRO_EM_USO;
            case 1452: return Tipo.REFERENCIA_INEXISTENTE;
            case 3819: return Tipo.CHECK;
            case 1048: return Tipo.NAO_NULO;
            default:
                String estado = e.getSQLState();
                return estado != null && estado.startsWith("23") ? Tipo.OUTRO : null;
        }
    }

    static String restricao(String mensagem) {
        if (mensagem == null) {
            return null;
        }
        for (Pattern padrao : PADROES_RESTRICAO) {
            Matcher m = padrao.matcher(mensagem);
            if (m.find()) {
                return m.group(1);
            }
        }
        return null;
    }
}
