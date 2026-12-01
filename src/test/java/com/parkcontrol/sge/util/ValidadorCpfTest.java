package com.parkcontrol.sge.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidadorCpfTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "52998224725",      // exemplo clássico de documentação
            "529.982.247-25",
            "11144477735",
            "  111.444.777-35 ", // espaços nas pontas são ignorados
            "12345678909",
            "00000000191"       // primeiro dígito verificador com resto < 2 -> 0
    })
    void aceitaCpfsValidos(String cpf) {
        assertTrue(ValidadorCpf.isValido(cpf), cpf);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "52998224724",       // segundo dígito errado
            "52998224715",       // primeiro dígito errado
            "11111111111",       // dígitos repetidos (passam no módulo 11)
            "00000000000",
            "99999999999",
            "5299822472",        // 10 dígitos
            "529982247250",      // 12 dígitos
            "529.982.24725",     // máscara incompleta
            "529-982-247.25",    // máscara errada
            "529.982.247-2a",
            "CPF52998224725",
            "00000000001"        // formato antigo do seed (sem dígito válido)
    })
    void rejeitaCpfsInvalidos(String cpf) {
        assertFalse(ValidadorCpf.isValido(cpf), String.valueOf(cpf));
    }

    @Test
    void normalizaRemovendoMascara() {
        assertEquals("52998224725", ValidadorCpf.normalizar("529.982.247-25"));
        assertEquals("52998224725", ValidadorCpf.normalizar(" 52998224725 "));
    }

    @Test
    void formataComMascara() {
        assertEquals("529.982.247-25", ValidadorCpf.formatar("52998224725"));
    }

    @Test
    void normalizarEFormatarRecusamCpfInvalido() {
        assertThrows(IllegalArgumentException.class, () -> ValidadorCpf.normalizar("52998224724"));
        assertThrows(IllegalArgumentException.class, () -> ValidadorCpf.formatar(null));
    }

    @Test
    void cpfsGeradosSaoValidos() {
        Random random = new Random(42);
        for (int i = 0; i < 10_000; i++) {
            String cpf = ValidadorCpf.gerar(random);
            assertEquals(11, cpf.length());
            assertTrue(ValidadorCpf.isValido(cpf), cpf);
        }
        assertTrue(ValidadorCpf.isValido(ValidadorCpf.gerar()));
    }
}
