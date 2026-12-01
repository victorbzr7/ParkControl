package com.parkcontrol.sge;

import com.parkcontrol.sge.dao.PersistenciaException;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagnosticoTest {

    @Test
    void terminalMostraCadaCausaEmUmaLinha() {
        PersistenciaException erro = new PersistenciaException("Não foi possível conectar ao banco de dados.",
                new SQLException("Communications link failure\n\nThe last packet sent..."));
        LogRecord r = new LogRecord(Level.SEVERE, "Falha ao conectar ao banco de dados");
        r.setThrown(erro);

        String texto = Diagnostico.formatarParaTerminal(r);
        String[] linhas = texto.split("\\R");

        assertTrue(linhas[0].contains("ERRO: Falha ao conectar ao banco de dados"), linhas[0]);
        assertTrue(linhas[1].contains("PersistenciaException: Não foi possível conectar"), linhas[1]);
        assertTrue(linhas[2].contains("SQLException: Communications link failure The last packet sent..."), linhas[2]);
        assertEquals(3, linhas.length, "mensagens com quebra de linha devem virar uma linha só");
    }

    @Test
    void mensagemDoDialogoIncluiACausaRaiz() {
        PersistenciaException erro = new PersistenciaException("Não foi possível conectar ao banco de dados.",
                new SQLException("Access denied for user 'sge_app'@'localhost'"));
        String texto = Diagnostico.descrever(erro);
        assertTrue(texto.startsWith("Não foi possível conectar"), texto);
        assertTrue(texto.contains("Causa: Access denied"), texto);
    }
}
