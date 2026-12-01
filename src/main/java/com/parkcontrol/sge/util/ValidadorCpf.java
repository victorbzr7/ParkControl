package com.parkcontrol.sge.util;

import java.security.SecureRandom;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * Validação de CPF pelos dígitos verificadores (módulo 11).
 *
 * <p>Aceita o CPF só com dígitos ({@code 52998224725}) ou com a máscara completa
 * ({@code 529.982.247-25}). No banco o CPF é guardado sem máscara
 * ({@code CHAR(11)}); use {@link #normalizar(String)} antes de gravar.</p>
 */
public final class ValidadorCpf {

    private static final Pattern FORMATO = Pattern.compile("\\d{11}|\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}");

    private ValidadorCpf() {
    }

    /**
     * @return {@code true} se o CPF tem formato aceito, não é uma sequência de
     *         dígitos repetidos e os dois dígitos verificadores conferem.
     */
    public static boolean isValido(String cpf) {
        if (cpf == null) {
            return false;
        }
        String texto = cpf.trim();
        if (!FORMATO.matcher(texto).matches()) {
            return false;
        }
        String digitos = texto.replaceAll("\\D", "");
        if (digitos.chars().distinct().count() == 1) {
            return false; // 000.000.000-00, 111.111.111-11, ...
        }
        int[] d = new int[11];
        for (int i = 0; i < 11; i++) {
            d[i] = digitos.charAt(i) - '0';
        }
        return d[9] == digitoVerificador(d, 9) && d[10] == digitoVerificador(d, 10);
    }

    /**
     * Remove a máscara e devolve os 11 dígitos, pronto para gravar no banco.
     *
     * @throws IllegalArgumentException se o CPF for inválido
     */
    public static String normalizar(String cpf) {
        if (!isValido(cpf)) {
            throw new IllegalArgumentException("CPF inválido.");
        }
        return cpf.trim().replaceAll("\\D", "");
    }

    /**
     * Formata um CPF válido como {@code 000.000.000-00}.
     *
     * @throws IllegalArgumentException se o CPF for inválido
     */
    public static String formatar(String cpf) {
        String d = normalizar(cpf);
        return d.substring(0, 3) + "." + d.substring(3, 6) + "." + d.substring(6, 9) + "-" + d.substring(9);
    }

    /** Gera um CPF aleatório válido (11 dígitos, sem máscara), útil para testes. */
    public static String gerar() {
        return gerar(new SecureRandom());
    }

    /** Gera um CPF aleatório válido usando o gerador informado (permite testes reprodutíveis). */
    public static String gerar(Random random) {
        int[] d = new int[11];
        do {
            for (int i = 0; i < 9; i++) {
                d[i] = random.nextInt(10);
            }
        } while (todosIguais(d));
        d[9] = digitoVerificador(d, 9);
        d[10] = digitoVerificador(d, 10);
        StringBuilder sb = new StringBuilder(11);
        for (int v : d) {
            sb.append(v);
        }
        return sb.toString();
    }

    /** Calcula o dígito na posição {@code pos} (9 ou 10) a partir dos anteriores. */
    private static int digitoVerificador(int[] d, int pos) {
        int soma = 0;
        for (int i = 0; i < pos; i++) {
            soma += d[i] * (pos + 1 - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static boolean todosIguais(int[] d) {
        for (int i = 1; i < 9; i++) {
            if (d[i] != d[0]) {
                return false;
            }
        }
        return true;
    }
}
