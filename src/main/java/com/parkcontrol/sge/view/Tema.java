package com.parkcontrol.sge.view;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Identidade visual do ParkControl (mesma paleta do painel web anterior).
 *
 * <p><b>Telas novas devem usar as cores, fontes e fábricas desta classe</b> em vez de
 * {@code new Color(...)} ou {@code new Font(...)} soltos. O tema é aplicado uma única
 * vez, no início do {@code main} ({@link #aplicar()}).</p>
 */
public final class Tema {

    private static final Logger LOG = Logger.getLogger(Tema.class.getName());

    // ------------------------------------------------------------------ cores
    /** Faixa superior (menu e cabeçalho). */
    public static final Color CABECALHO = new Color(0x102B4F);
    public static final Color CABECALHO_TEXTO = Color.WHITE;
    public static final Color CABECALHO_TEXTO_SECUNDARIO = new Color(0xC2D7EB);
    public static final Color CABECALHO_HOVER = new Color(0x1C406D);
    /** Fundo das telas. */
    public static final Color FUNDO = new Color(0xF5F7FB);
    /** Fundo dos cards. */
    public static final Color CARD = Color.WHITE;
    public static final Color BORDA = new Color(0xE2E8F0);
    public static final Color BORDA_CAMPO = new Color(0xCBD6E5);
    /** Destaque: botões principais, seleção e foco. */
    public static final Color DESTAQUE = new Color(0x1764A5);
    public static final Color DESTAQUE_CLARO = new Color(0xEDF5FF);
    public static final Color TEXTO = new Color(0x15253E);
    public static final Color TEXTO_SECUNDARIO = new Color(0x687791);
    /** Números grandes dos indicadores. */
    public static final Color NUMERO = new Color(0x143862);
    public static final Color LINHA_ZEBRA = new Color(0xF8FAFD);
    public static final Color SUCESSO = new Color(0x13714B);
    public static final Color ERRO = new Color(0xB3261E);

    // ------------------------------------------------------------------ fontes
    public static final String FAMILIA = familiaDisponivel("Segoe UI");
    public static final Font FONTE = new Font(FAMILIA, Font.PLAIN, 13);
    public static final Font FONTE_NEGRITO = FONTE.deriveFont(Font.BOLD);
    public static final Font FONTE_PEQUENA = FONTE.deriveFont(12f);
    public static final Font FONTE_MARCA = new Font(FAMILIA, Font.BOLD, 21);
    public static final Font FONTE_TITULO_PAGINA = new Font(FAMILIA, Font.BOLD, 24);
    public static final Font FONTE_TITULO = new Font(FAMILIA, Font.BOLD, 17);
    public static final Font FONTE_ROTULO_SECAO = new Font(FAMILIA, Font.BOLD, 11);
    public static final Font FONTE_NUMERO = new Font(FAMILIA, Font.BOLD, 34);
    public static final Font FONTE_PLACA = new Font(FAMILIA, Font.BOLD, 18);

    /** Raio dos cantos dos cards (px). */
    public static final int ARCO_CARD = 16;

    private Tema() {
    }

    /**
     * Instala o FlatLaf claro com a paleta do ParkControl. Chamar uma vez, no início
     * do {@code main}, antes de criar qualquer componente. Se falhar, a aplicação
     * segue com a aparência padrão do Java (e o motivo vai para o log).
     */
    public static void aplicar() {
        try {
            FlatLaf.setGlobalExtraDefaults(propriedades());
            FlatLightLaf.setup();
            UIManager.put("defaultFont", FONTE);
        } catch (RuntimeException | LinkageError e) {
            LOG.log(Level.WARNING, "Não foi possível aplicar o tema FlatLaf; usando a aparência padrão.", e);
        }
    }

    private static Map<String, String> propriedades() {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("@accentColor", hex(DESTAQUE));
        p.put("@background", hex(FUNDO));
        p.put("@foreground", hex(TEXTO));
        p.put("@disabledForeground", "#9aa6b8");
        p.put("TextField.placeholderForeground", "#b3bdcb"); // dica bem mais clara que o texto digitado
        p.put("PasswordField.placeholderForeground", "#b3bdcb");
        p.put("Component.arc", "10");
        p.put("Button.arc", "10");
        p.put("TextComponent.arc", "10");
        p.put("Component.focusWidth", "2");
        p.put("Component.borderColor", hex(BORDA_CAMPO));
        p.put("Component.focusedBorderColor", hex(DESTAQUE));
        p.put("Component.focusColor", "#65b5fa80");
        p.put("TextField.background", "#ffffff");
        p.put("PasswordField.background", "#ffffff");
        p.put("Button.background", "#ffffff");
        p.put("Button.foreground", "#1b4e80");
        p.put("Button.borderColor", "#ced9e6");
        p.put("Button.default.background", hex(DESTAQUE));
        p.put("Button.default.foreground", "#ffffff");
        p.put("Button.default.focusedBackground", hex(DESTAQUE));
        p.put("Button.default.hoverBackground", "#13578f");
        p.put("Button.default.pressedBackground", "#104a7a");
        p.put("Button.default.boldText", "true");
        // Barra de título (FlatLaf no Windows) e menu na faixa escura do cabeçalho
        p.put("TitlePane.unifiedBackground", "false");
        p.put("TitlePane.background", hex(CABECALHO));
        p.put("TitlePane.inactiveBackground", hex(CABECALHO));
        p.put("TitlePane.foreground", hex(CABECALHO_TEXTO));
        p.put("TitlePane.inactiveForeground", hex(CABECALHO_TEXTO_SECUNDARIO));
        p.put("TitlePane.embeddedForeground", hex(CABECALHO_TEXTO_SECUNDARIO));
        p.put("TitlePane.buttonHoverBackground", hex(CABECALHO_HOVER));
        p.put("TitlePane.buttonPressedBackground", "#24507f");
        p.put("MenuBar.background", hex(CABECALHO));
        p.put("MenuBar.foreground", hex(CABECALHO_TEXTO));
        p.put("MenuBar.borderColor", hex(CABECALHO));
        p.put("MenuBar.hoverBackground", hex(CABECALHO_HOVER));
        p.put("MenuBar.selectionBackground", hex(CABECALHO_HOVER));
        p.put("MenuBar.selectionForeground", hex(CABECALHO_TEXTO));
        p.put("MenuBar.underlineSelectionColor", "#65b5fa");
        p.put("PopupMenu.background", "#ffffff");
        p.put("MenuItem.selectionBackground", hex(DESTAQUE_CLARO));
        p.put("MenuItem.selectionForeground", hex(DESTAQUE));
        // Tabela: linhas zebradas e cabeçalho discreto
        p.put("Table.alternateRowColor", hex(LINHA_ZEBRA));
        p.put("Table.background", "#ffffff");
        p.put("Table.gridColor", "#edf0f5");
        p.put("Table.showHorizontalLines", "true");
        p.put("Table.showVerticalLines", "false");
        p.put("Table.intercellSpacing", "0,1");
        p.put("Table.cellMargins", "2,10,2,10");
        p.put("Table.rowHeight", "32");
        p.put("TableHeader.cellMargins", "2,10,2,10");
        p.put("Table.selectionBackground", hex(DESTAQUE));
        p.put("Table.selectionForeground", "#ffffff");
        p.put("Table.selectionInactiveBackground", "#d6e6f5");
        p.put("Table.selectionInactiveForeground", hex(TEXTO));
        p.put("TableHeader.background", "#ffffff");
        p.put("TableHeader.foreground", "#6b7e96");
        p.put("TableHeader.bottomSeparatorColor", hex(BORDA));
        p.put("TableHeader.separatorColor", "#ffffff");
        p.put("TableHeader.height", "34");
        p.put("ScrollPane.background", "#ffffff");
        p.put("OptionPane.background", hex(FUNDO));
        p.put("ToolTip.background", "#ffffff");
        return p;
    }

    // ------------------------------------------------------------------ fábricas

    /** Card branco com borda {@link #BORDA}, cantos arredondados e margem interna. */
    public static JPanel criarCard(LayoutManager layout) {
        Card card = new Card(layout);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        return card;
    }

    public static JPanel criarCard() {
        return criarCard(new BorderLayout());
    }

    /** Botão de ação principal (fundo {@link #DESTAQUE}, texto branco). */
    public static JButton criarBotaoPrimario(String texto) {
        JButton botao = new JButton(texto);
        botao.setBackground(DESTAQUE);
        botao.setForeground(Color.WHITE);
        botao.setFont(FONTE_NEGRITO);
        return botao;
    }

    /** Botão secundário (fundo branco, borda clara). */
    public static JButton criarBotaoSecundario(String texto) {
        JButton botao = new JButton(texto);
        botao.setFont(FONTE_NEGRITO);
        return botao;
    }

    /** Nome "ParkControl" com o ícone da marca (círculo com ponto, como no painel web). */
    public static JLabel criarMarca(Font fonte, Color cor) {
        JLabel marca = rotulo("ParkControl", fonte, cor);
        marca.setIcon(new IconeMarca(Math.round(fonte.getSize2D() * 0.8f), cor));
        marca.setIconTextGap(Math.round(fonte.getSize2D() * 0.4f));
        return marca;
    }

    /** Texto de um menu de primeiro nível (fica sobre a faixa escura). */
    public static void estilizarMenuCabecalho(JComponent menu) {
        menu.setForeground(CABECALHO_TEXTO);
    }

    /** Título de seção/card. */
    public static JLabel criarTitulo(String texto) {
        return rotulo(texto, FONTE_TITULO, TEXTO);
    }

    /** Título principal de uma tela. */
    public static JLabel criarTituloPagina(String texto) {
        return rotulo(texto, FONTE_TITULO_PAGINA, TEXTO);
    }

    /** Texto explicativo em cinza. */
    public static JLabel criarTextoSecundario(String texto) {
        return rotulo(texto, FONTE, TEXTO_SECUNDARIO);
    }

    /** Rótulo pequeno em maiúsculas acima de um título (ex.: "CONTROLE DE MOVIMENTAÇÃO"). */
    public static JLabel criarRotuloSecao(String texto) {
        return rotulo(texto.toUpperCase(), FONTE_ROTULO_SECAO, DESTAQUE);
    }

    /** Rótulo de campo de formulário. */
    public static JLabel criarRotuloCampo(String texto) {
        return rotulo(texto, FONTE_NEGRITO.deriveFont(12.5f), new Color(0x3F5069));
    }

    /** Texto de exemplo exibido dentro de um campo vazio (recurso do FlatLaf). */
    public static void definirDica(JComponent campo, String dica) {
        campo.putClientProperty("JTextField.placeholderText", dica);
    }

    /**
     * Usa {@code fontePreenchido} quando o campo tem texto e a mesma fonte sem negrito
     * quando está vazio: a dica (desenhada com a fonte do campo) não parece valor digitado.
     */
    public static void fonteQuandoPreenchido(JTextField campo, Font fontePreenchido) {
        Font vazio = fontePreenchido.deriveFont(Font.PLAIN);
        Runnable ajustar = () -> campo.setFont(campo.getText().isEmpty() ? vazio : fontePreenchido);
        campo.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                ajustar.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                ajustar.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                ajustar.run();
            }
        });
        ajustar.run();
    }

    private static JLabel rotulo(String texto, Font fonte, Color cor) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(fonte);
        rotulo.setForeground(cor);
        return rotulo;
    }

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    private static String familiaDisponivel(String preferida) {
        try {
            String[] familias = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            if (Arrays.asList(familias).contains(preferida)) {
                return preferida;
            }
        } catch (RuntimeException | Error e) {
            // sem fontes do sistema (ex.: ambiente headless mínimo)
        }
        return Font.SANS_SERIF;
    }

    /** Ícone da marca desenhado em Java2D (não depende de a fonte ter o símbolo). */
    private static final class IconeMarca implements Icon {
        private final int tamanho;
        private final Color cor;

        IconeMarca(int tamanho, Color cor) {
            this.tamanho = tamanho;
            this.cor = cor;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(cor);
                float traco = Math.max(1.5f, tamanho / 8f);
                g2.setStroke(new BasicStroke(traco));
                int m = Math.round(traco / 2) + 1;
                g2.drawOval(x + m, y + m, tamanho - 2 * m, tamanho - 2 * m);
                int miolo = tamanho / 3;
                g2.fillOval(x + (tamanho - miolo) / 2, y + (tamanho - miolo) / 2, miolo, miolo);
            } finally {
                g2.dispose();
            }
        }

        @Override
        public int getIconWidth() {
            return tamanho;
        }

        @Override
        public int getIconHeight() {
            return tamanho;
        }
    }

    /** Painel branco de cantos arredondados. */
    private static final class Card extends JPanel {
        private static final long serialVersionUID = 1L;

        Card(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBackground(CARD);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARCO_CARD, ARCO_CARD);
                g2.setColor(BORDA);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARCO_CARD, ARCO_CARD);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
