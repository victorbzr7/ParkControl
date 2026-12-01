package com.parkcontrol.sge.service;

import com.parkcontrol.sge.model.Configuracao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Cálculo automático de permanência (RF15, RN04) e do valor a pagar (RF16).
 *
 * <p>Regra de cobrança (mesma do MVP anterior): toda hora <b>iniciada</b> é
 * cobrada. A primeira hora custa {@code tarifaPrimeiraHora}; cada hora
 * adicional iniciada custa {@code tarifaHoraAdicional}. Permanência de até
 * 60 minutos paga só a primeira hora; 60 min e 1 s já paga duas horas.</p>
 */
public final class CalculadoraTarifa {

    private CalculadoraTarifa() {
    }

    /** Minutos completos de permanência (valor gravado em {@code tempo_total_min}). */
    public static int minutos(LocalDateTime entrada, LocalDateTime saida) {
        return Math.toIntExact(duracao(entrada, saida).toMinutes());
    }

    /** Horas iniciadas, no mínimo 1. */
    public static long horasCobradas(LocalDateTime entrada, LocalDateTime saida) {
        long segundos = duracao(entrada, saida).getSeconds();
        long horas = (segundos + 3599) / 3600;
        return Math.max(1, horas);
    }

    public static BigDecimal valor(LocalDateTime entrada, LocalDateTime saida, Configuracao configuracao) {
        long adicionais = horasCobradas(entrada, saida) - 1;
        return configuracao.getTarifaPrimeiraHora()
                .add(configuracao.getTarifaHoraAdicional().multiply(BigDecimal.valueOf(adicionais)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Formata minutos como "2 h 05 min" (ou "45 min"). */
    public static String formatarTempo(int minutos) {
        if (minutos < 60) {
            return minutos + " min";
        }
        return String.format("%d h %02d min", minutos / 60, minutos % 60);
    }

    private static Duration duracao(LocalDateTime entrada, LocalDateTime saida) {
        if (entrada == null || saida == null) {
            throw new IllegalArgumentException("Entrada e saída são obrigatórias.");
        }
        Duration d = Duration.between(entrada, saida);
        if (d.isNegative()) {
            throw new IllegalArgumentException("A saída não pode ser anterior à entrada.");
        }
        return d;
    }
}
