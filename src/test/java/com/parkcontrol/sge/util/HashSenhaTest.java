package com.parkcontrol.sge.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HashSenhaTest {

    @Test
    void hashDoSeedConfereComASenhaDocumentada() throws Exception {
        String seed = Files.readString(Path.of("sql/seed.sql"));
        Matcher m = Pattern.compile("'(pbkdf2_sha256\\$[^']+)'").matcher(seed);
        assertTrue(m.find(), "seed.sql deve conter o hash do administrador");
        String hash = m.group(1);

        assertTrue(HashSenha.verificar("admin123".toCharArray(), hash));
        assertFalse(HashSenha.verificar("Admin123".toCharArray(), hash));
    }

    @Test
    void gerarEVerificar() {
        String hash = HashSenha.gerar("s3nh@ Forte".toCharArray());
        assertTrue(hash.matches("pbkdf2_sha256\\$600000\\$[A-Za-z0-9+/]{22}\\$[A-Za-z0-9+/]{43}"), hash);
        assertTrue(HashSenha.verificar("s3nh@ Forte".toCharArray(), hash));
        assertFalse(HashSenha.verificar("s3nh@ forte".toCharArray(), hash));
        assertFalse(HashSenha.verificar("".toCharArray(), hash));
    }

    @Test
    void mesmaSenhaGeraHashesDiferentesPorCausaDoSalt() {
        String a = HashSenha.gerar("igual".toCharArray());
        String b = HashSenha.gerar("igual".toCharArray());
        assertNotEquals(a, b);
        assertTrue(HashSenha.verificar("igual".toCharArray(), a));
        assertTrue(HashSenha.verificar("igual".toCharArray(), b));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "texto-puro",
            "admin123",
            "pbkdf2_sha256$600000$abc",
            "bcrypt$600000$Qcq7vJbRbe5aKnKlSi+Q5g$b2DaH7JOXFnmq/4DN2BDx/I2ias22VAaxswc2bxXn6Y",
            "pbkdf2_sha256$x$Qcq7vJbRbe5aKnKlSi+Q5g$b2DaH7JOXFnmq/4DN2BDx/I2ias22VAaxswc2bxXn6Y",
            "pbkdf2_sha256$1$Qcq7vJbRbe5aKnKlSi+Q5g$b2DaH7JOXFnmq/4DN2BDx/I2ias22VAaxswc2bxXn6Y",
            "pbkdf2_sha256$600000$!!!$b2DaH7JOXFnmq/4DN2BDx/I2ias22VAaxswc2bxXn6Y",
            "pbkdf2_sha256$600000$$b2DaH7JOXFnmq/4DN2BDx/I2ias22VAaxswc2bxXn6Y"
    })
    void hashMalformadoNuncaAutentica(String hash) {
        assertFalse(HashSenha.verificar("admin123".toCharArray(), hash));
    }

    @Test
    void entradasNulasOuVazias() {
        assertFalse(HashSenha.verificar(null, "x"));
        assertFalse(HashSenha.verificar("x".toCharArray(), null));
        assertThrows(IllegalArgumentException.class, () -> HashSenha.gerar(new char[0]));
        assertThrows(IllegalArgumentException.class, () -> HashSenha.gerar(null));
    }

    @Test
    void limparApagaOArray() {
        char[] senha = "segredo".toCharArray();
        HashSenha.limpar(senha);
        assertArrayEquals(new char[7], senha);
    }
}
