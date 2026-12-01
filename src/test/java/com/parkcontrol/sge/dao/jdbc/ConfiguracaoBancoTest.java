package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.PersistenciaException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Leitura do config/db.properties (teste unitário: não conecta ao banco). */
class ConfiguracaoBancoTest {

    @TempDir
    Path pasta;

    @AfterEach
    void limparPropriedade() {
        System.clearProperty("sge.config");
    }

    private Path arquivo(String conteudo) throws Exception {
        Path p = pasta.resolve("db.properties");
        Files.writeString(p, conteudo, StandardCharsets.UTF_8);
        System.setProperty("sge.config", p.toString());
        return p;
    }

    @Test
    void leArquivoNormal() throws Exception {
        Path p = arquivo("db.url=jdbc:mysql://localhost:3306/sge\ndb.usuario=sge_app\ndb.senha=abc\n");
        ConfiguracaoBanco c = ConfiguracaoBanco.carregar("db.url", "SGE_DB_URL", Map.of());
        assertEquals("jdbc:mysql://localhost:3306/sge", c.getUrl());
        assertEquals("sge_app", c.getUsuario());
        assertEquals("abc", c.getSenha());
        assertEquals("arquivo " + p.toAbsolutePath(), c.getOrigem());
    }

    @Test
    void ignoraBomDoBlocoDeNotas() throws Exception {
        arquivo("﻿db.url=jdbc:mysql://localhost:3306/sge\ndb.usuario=sge_app\ndb.senha=abc\n");
        assertEquals("jdbc:mysql://localhost:3306/sge",
                ConfiguracaoBanco.carregar("db.url", "SGE_DB_URL", Map.of()).getUrl());
    }

    @Test
    void variavelDeAmbienteTemPrioridade() throws Exception {
        arquivo("db.url=jdbc:mysql://localhost:3306/sge\ndb.usuario=sge_app\ndb.senha=abc\n");
        ConfiguracaoBanco c = ConfiguracaoBanco.carregar("db.url", "SGE_DB_URL",
                Map.of("SGE_DB_URL", "jdbc:mysql://outro:3306/sge", "SGE_DB_SENHA", "xyz"));
        assertEquals("jdbc:mysql://outro:3306/sge", c.getUrl());
        assertEquals("xyz", c.getSenha());
        assertEquals("variável de ambiente SGE_DB_URL", c.getOrigem());
    }

    @Test
    void arquivoInexistenteExplicaACausa() {
        System.setProperty("sge.config", pasta.resolve("nao-existe.properties").toString());
        PersistenciaException e = assertThrows(PersistenciaException.class,
                () -> ConfiguracaoBanco.carregar("db.url", "SGE_DB_URL", Map.of()));
        assertTrue(e.getMessage().contains("não existe"), e.getMessage());
        assertTrue(e.getMessage().contains("nao-existe.properties"), e.getMessage());
    }

    @Test
    void arquivoSemAsChavesExplicaACausa() throws Exception {
        arquivo("db.test.url=jdbc:mysql://localhost:3306/sge_test\n");
        PersistenciaException e = assertThrows(PersistenciaException.class,
                () -> ConfiguracaoBanco.carregar("db.url", "SGE_DB_URL", Map.of()));
        assertTrue(e.getMessage().contains("não tem as chaves db.url"), e.getMessage());
    }

    @Test
    void toStringNuncaMostraASenha() throws Exception {
        arquivo("db.url=jdbc:mysql://localhost:3306/sge\ndb.usuario=sge_app\ndb.senha=segredo123\n");
        assertFalse(ConfiguracaoBanco.carregar("db.url", "SGE_DB_URL", Map.of()).toString().contains("segredo123"));
    }
}
