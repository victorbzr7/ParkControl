package com.parkcontrol.sge.service;

import com.parkcontrol.sge.model.Configuracao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CalculadoraTarifaTest {

    private static final LocalDateTime ENTRADA = LocalDateTime.of(2026, 12, 1, 8, 0, 0);
    private static final Configuracao TARIFA = new Configuracao(100, new BigDecimal("10.00"), new BigDecimal("5.00"));

    /** Mesmos valores da regra do MVP: R$ 10 na 1ª hora e R$ 5 por hora adicional iniciada. */
    @ParameterizedTest(name = "{0}s -> {1} min, {2} h, R$ {3}")
    @CsvSource({
            "0,      0,   1, 10.00",
            "59,     0,   1, 10.00",
            "1800,   30,  1, 10.00",
            "3600,   60,  1, 10.00",
            "3601,   60,  2, 15.00",
            "7200,   120, 2, 15.00",
            "7260,   121, 3, 20.00",
            "86400,  1440, 24, 125.00"
    })
    void calculaTempoEValor(long segundos, int minutos, long horas, String valor) {
        LocalDateTime saida = ENTRADA.plusSeconds(segundos);
        assertEquals(minutos, CalculadoraTarifa.minutos(ENTRADA, saida));
        assertEquals(horas, CalculadoraTarifa.horasCobradas(ENTRADA, saida));
        assertEquals(new BigDecimal(valor), CalculadoraTarifa.valor(ENTRADA, saida, TARIFA));
    }

    @Test
    void usaAsTarifasDaConfiguracao() {
        Configuracao outra = new Configuracao(10, new BigDecimal("7.5"), new BigDecimal("2.25"));
        assertEquals(new BigDecimal("12.00"), CalculadoraTarifa.valor(ENTRADA, ENTRADA.plusMinutes(150), outra));
    }

    @Test
    void saidaAntesDaEntradaEhErro() {
        assertThrows(IllegalArgumentException.class, () -> CalculadoraTarifa.minutos(ENTRADA, ENTRADA.minusSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> CalculadoraTarifa.minutos(null, ENTRADA));
    }

    @Test
    void formataTempo() {
        assertEquals("0 min", CalculadoraTarifa.formatarTempo(0));
        assertEquals("45 min", CalculadoraTarifa.formatarTempo(45));
        assertEquals("1 h 00 min", CalculadoraTarifa.formatarTempo(60));
        assertEquals("2 h 05 min", CalculadoraTarifa.formatarTempo(125));
    }
}
