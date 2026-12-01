package com.parkcontrol.sge.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * Hash de senhas com PBKDF2-HMAC-SHA256 e salt aleatório (RNF06), só com o JDK.
 *
 * <p>Formato gravado em {@code administrador.senha_hash}:</p>
 * <pre>pbkdf2_sha256$&lt;iterações&gt;$&lt;salt Base64&gt;$&lt;hash Base64&gt;</pre>
 * <p>Base64 padrão sem preenchimento ({@code =}). Como as iterações ficam no
 * próprio hash, aumentar {@link #ITERACOES} no futuro não invalida senhas antigas.</p>
 */
public final class HashSenha {

    public static final String ALGORITMO = "pbkdf2_sha256";
    public static final int ITERACOES = 600_000;
    private static final int BYTES_SALT = 16;
    private static final int BITS_CHAVE = 256;
    private static final int ITERACOES_MINIMAS = 10_000;
    private static final int ITERACOES_MAXIMAS = 10_000_000;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder B64 = Base64.getEncoder().withoutPadding();
    private static final Base64.Decoder B64_DEC = Base64.getDecoder();

    private HashSenha() {
    }

    /** Gera o hash de uma nova senha, com salt aleatório. */
    public static String gerar(char[] senha) {
        if (senha == null || senha.length == 0) {
            throw new IllegalArgumentException("Senha vazia.");
        }
        byte[] salt = new byte[BYTES_SALT];
        RANDOM.nextBytes(salt);
        byte[] hash = derivar(senha, salt, ITERACOES);
        return ALGORITMO + "$" + ITERACOES + "$" + B64.encodeToString(salt) + "$" + B64.encodeToString(hash);
    }

    /**
     * Confere a senha com o hash gravado, em tempo constante.
     *
     * @return {@code false} se a senha não confere ou se o hash estiver em formato inválido
     */
    public static boolean verificar(char[] senha, String hashGravado) {
        if (senha == null || hashGravado == null) {
            return false;
        }
        String[] partes = hashGravado.split("\\$");
        if (partes.length != 4 || !ALGORITMO.equals(partes[0])) {
            return false;
        }
        try {
            int iteracoes = Integer.parseInt(partes[1]);
            if (iteracoes < ITERACOES_MINIMAS || iteracoes > ITERACOES_MAXIMAS) {
                return false;
            }
            byte[] salt = B64_DEC.decode(partes[2]);
            byte[] esperado = B64_DEC.decode(partes[3]);
            if (salt.length == 0 || esperado.length == 0) {
                return false;
            }
            byte[] calculado = derivar(senha, salt, iteracoes, esperado.length * 8);
            return MessageDigest.isEqual(esperado, calculado);
        } catch (IllegalArgumentException e) { // número ou Base64 inválido
            return false;
        }
    }

    private static byte[] derivar(char[] senha, byte[] salt, int iteracoes) {
        return derivar(senha, salt, iteracoes, BITS_CHAVE);
    }

    private static byte[] derivar(char[] senha, byte[] salt, int iteracoes, int bits) {
        PBEKeySpec spec = new PBEKeySpec(senha, salt, iteracoes, bits);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 indisponível no JDK.", e);
        } finally {
            spec.clearPassword();
        }
    }

    /** Apaga o conteúdo de um array de senha (boa prática após o uso). */
    public static void limpar(char[] senha) {
        if (senha != null) {
            Arrays.fill(senha, '\0');
        }
    }
}
