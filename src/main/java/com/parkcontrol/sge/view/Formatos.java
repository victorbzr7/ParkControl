package com.parkcontrol.sge.view;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatação de datas e valores em português do Brasil para as telas. */
public final class Formatos {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Formatos() {
    }

    public static String dataHora(LocalDateTime valor) {
        return valor == null ? "" : DATA_HORA.format(valor);
    }

    public static String hora(LocalDateTime valor) {
        return valor == null ? "" : HORA.format(valor);
    }

    /** {@code R$ 10,00}. */
    public static String moeda(BigDecimal valor) {
        if (valor == null) {
            return "";
        }
        // NumberFormat não é thread-safe: uma instância por chamada.
        return NumberFormat.getCurrencyInstance(PT_BR).format(valor).replace(' ', ' ');
    }
}
