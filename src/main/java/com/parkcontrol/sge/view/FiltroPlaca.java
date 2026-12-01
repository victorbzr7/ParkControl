package com.parkcontrol.sge.view;

import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
import java.util.Locale;

/**
 * Campo de placa: converte para maiúsculas, aceita só letras sem acento,
 * dígitos e hífen, e limita a 8 caracteres ({@code ABC-1234}).
 */
public final class FiltroPlaca extends DocumentFilter {

    static final int MAXIMO = 8;

    private FiltroPlaca() {
    }

    public static void aplicar(JTextComponent campo) {
        ((AbstractDocument) campo.getDocument()).setDocumentFilter(new FiltroPlaca());
    }

    @Override
    public void insertString(FilterBypass fb, int offset, String texto, AttributeSet attr) throws BadLocationException {
        replace(fb, offset, 0, texto, attr);
    }

    @Override
    public void replace(FilterBypass fb, int offset, int tamanho, String texto, AttributeSet attrs)
            throws BadLocationException {
        String limpo = limpar(texto);
        int espaco = MAXIMO - (fb.getDocument().getLength() - tamanho);
        if (limpo.length() > espaco) {
            limpo = limpo.substring(0, Math.max(0, espaco));
        }
        super.replace(fb, offset, tamanho, limpo, attrs);
    }

    static String limpar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9-]", "");
    }
}
