package com.parkcontrol.sge.view;

import com.formdev.flatlaf.FlatLightLaf;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/** A paleta segue o painel web anterior e o tema instala o FlatLaf claro. */
class TemaTest {

    @Test
    void paletaDoPainelWeb() {
        assertEquals(new Color(0x102B4F), Tema.CABECALHO);
        assertEquals(new Color(0xF5F7FB), Tema.FUNDO);
        assertEquals(new Color(0xE2E8F0), Tema.BORDA);
        assertEquals(new Color(0x1764A5), Tema.DESTAQUE);
        assertEquals(new Color(0x15253E), Tema.TEXTO);
        assertEquals(new Color(0x687791), Tema.TEXTO_SECUNDARIO);
        assertEquals(Color.WHITE, Tema.CARD);
    }

    @Test
    void aplicarInstalaFlatLafComZebraESelecaoNoDestaque() {
        Tema.aplicar();
        assertInstanceOf(FlatLightLaf.class, UIManager.getLookAndFeel());
        assertEquals(Tema.LINHA_ZEBRA.getRGB(), UIManager.getColor("Table.alternateRowColor").getRGB());
        assertEquals(Tema.DESTAQUE.getRGB(), UIManager.getColor("Table.selectionBackground").getRGB());
        assertEquals(Tema.CABECALHO.getRGB(), UIManager.getColor("MenuBar.background").getRGB());
    }

    @Test
    void campoVazioMostraDicaSemNegritoEPreenchidoEmNegrito() {
        javax.swing.JTextField campo = new javax.swing.JTextField();
        Tema.fonteQuandoPreenchido(campo, Tema.FONTE_PLACA);
        assertFalse(campo.getFont().isBold(), "vazio: a dica não pode parecer valor digitado");
        campo.setText("TST1A11");
        assertEquals(Tema.FONTE_PLACA, campo.getFont());
        campo.setText("");
        assertFalse(campo.getFont().isBold());
    }

    @Test
    void fabricas() {
        JButton primario = Tema.criarBotaoPrimario("Entrar");
        assertEquals(Tema.DESTAQUE, primario.getBackground());
        assertEquals(Color.WHITE, primario.getForeground());

        JPanel card = Tema.criarCard();
        assertEquals(Tema.CARD, card.getBackground());
        assertFalse(card.isOpaque(), "o card pinta os próprios cantos arredondados");

        JLabel titulo = Tema.criarTitulo("Título");
        assertEquals(Tema.TEXTO, titulo.getForeground());
        assertEquals(Tema.FONTE_TITULO, titulo.getFont());
    }
}
