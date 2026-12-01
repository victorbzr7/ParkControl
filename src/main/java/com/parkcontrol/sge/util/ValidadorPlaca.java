package com.parkcontrol.sge.util;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Placas brasileiras: padrão antigo ({@code ABC1234} / {@code ABC-1234}) e
 * Mercosul ({@code ABC1D23}). No banco a placa é guardada normalizada:
 * maiúscula, sem hífen e sem espaços.
 */
public final class ValidadorPlaca {

    private static final Pattern PLACA = Pattern.compile("[A-Z]{3}[0-9][A-Z0-9][0-9]{2}");
    private static final Pattern PERMITIDO = Pattern.compile("[A-Za-z0-9\\s-]*");

    private ValidadorPlaca() {
    }

    public static boolean isValida(String placa) {
        if (placa == null || !PERMITIDO.matcher(placa).matches()) {
            return false;
        }
        return PLACA.matcher(limpar(placa)).matches();
    }

    /**
     * Devolve a placa no formato do banco ({@code ABC1D23}).
     *
     * @throws IllegalArgumentException se a placa for inválida
     */
    public static String normalizar(String placa) {
        if (!isValida(placa)) {
            throw new IllegalArgumentException("Placa inválida. Use o formato ABC1234 ou ABC1D23.");
        }
        return limpar(placa);
    }

    private static String limpar(String placa) {
        return placa.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }
}
