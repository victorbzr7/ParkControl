package com.parkcontrol.sge.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorPlacaTest {

    @ParameterizedTest
    @CsvSource({
            "ABC1234,  ABC1234",
            "abc1234,  ABC1234",
            "ABC-1234, ABC1234",
            "ABC1D23,  ABC1D23",
            "abc1d23,  ABC1D23",
            "' tst 1a11 ', TST1A11"
    })
    void normalizaPlacasValidas(String entrada, String esperado) {
        assertEquals(esperado, ValidadorPlaca.normalizar(entrada));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"AB1234", "ABCD123", "ABC12345", "1BC1234", "ABC1DD3", "ABC.1234", "ÁBC1234", "ABC_1234"})
    void rejeitaPlacasInvalidas(String placa) {
        assertFalse(ValidadorPlaca.isValida(placa));
    }

    @Test
    void normalizarRecusaPlacaInvalida() {
        assertThrows(IllegalArgumentException.class, () -> ValidadorPlaca.normalizar("XYZ"));
    }
}
