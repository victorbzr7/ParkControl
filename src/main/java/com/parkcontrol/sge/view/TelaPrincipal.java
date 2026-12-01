package com.parkcontrol.sge.view;

import com.parkcontrol.sge.model.Administrador;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Janela principal com menu (RNF07/RNF08). Nesta versão, só login e
 * movimentação estão implementados; Cadastros e Relatórios já têm lugar no
 * menu para os módulos da equipe.
 *
 * <p><b>Para adicionar um módulo</b>: crie um {@code JPanel} que receba o
 * {@link ContextoAplicacao} e troque o item correspondente em
 * {@link #montarMenu()} por {@code item(..., () -> abrirModulo("chave", () -> new SeuPainel(contexto)))}.</p>
 */
public class TelaPrincipal extends JFrame {

    private static final long serialVersionUID = 1L;
    static final String TITULO = "ParkControl - Sistema de Gerenciamento de Estacionamento";
    private static final String CARTAO_INICIO = "inicio";
    static final String MODULO_MOVIMENTACAO = "movimentacao";

    private final transient ContextoAplicacao contexto;
    private final CardLayout cartoes = new CardLayout();
    private final JPanel area = new JPanel(cartoes);
    private final Map<String, JComponent> modulosAbertos = new HashMap<>();
    private final JLabel rotuloAdmin = new JLabel(" ");
    private final JLabel rotuloModulo = new JLabel(" ");

    public TelaPrincipal(ContextoAplicacao contexto) {
        super(TITULO);
        this.contexto = contexto;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 560));
        setJMenuBar(montarMenu());
        area.add(montarInicio(), CARTAO_INICIO);
        getContentPane().add(area, BorderLayout.CENTER);
        getContentPane().add(montarBarraStatus(), BorderLayout.SOUTH);
        pack();
        setSize(1180, 680);
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------------ menu

    private JMenuBar montarMenu() {
        JMenuBar barra = new JMenuBar();

        JMenu sistema = menu("Sistema", KeyEvent.VK_I);
        sistema.add(item("Trocar usuário", KeyEvent.VK_T, atalhoCtrl(KeyEvent.VK_L), this::trocarUsuario));
        sistema.addSeparator();
        sistema.add(item("Sair", KeyEvent.VK_S, atalhoCtrl(KeyEvent.VK_Q), this::sair));
        barra.add(sistema);

        JMenu movimentacao = menu("Movimentação", KeyEvent.VK_M);
        movimentacao.add(item("Entrada e saída de veículos", KeyEvent.VK_E, atalhoCtrl(KeyEvent.VK_M),
                this::abrirMovimentacao));
        barra.add(movimentacao);

        // EQUIPE: módulos de cadastro (RF01-RF12). Substitua cada item desabilitado
        // por item(..., () -> abrirModulo("chave", () -> new SeuPainel(contexto))).
        JMenu cadastros = menu("Cadastros", KeyEvent.VK_C);
        cadastros.add(emDesenvolvimento("Administradores"));
        cadastros.add(emDesenvolvimento("Donos de veículos"));
        cadastros.add(emDesenvolvimento("Veículos"));
        barra.add(cadastros);

        // EQUIPE: relatórios (RF18-RF20).
        JMenu relatorios = menu("Relatórios", KeyEvent.VK_R);
        relatorios.add(emDesenvolvimento("Relatório por período (PDF)"));
        barra.add(relatorios);

        return barra;
    }

    private static JMenu menu(String nome, int mnemonico) {
        JMenu menu = new JMenu(nome);
        menu.setMnemonic(mnemonico);
        return menu;
    }

    private static JMenuItem item(String nome, int mnemonico, KeyStroke atalho, Runnable acao) {
        JMenuItem item = new JMenuItem(nome, mnemonico);
        if (atalho != null) {
            item.setAccelerator(atalho);
        }
        item.addActionListener(e -> acao.run());
        return item;
    }

    private static JMenuItem emDesenvolvimento(String nome) {
        JMenuItem item = new JMenuItem(nome + " (em desenvolvimento)");
        item.setEnabled(false);
        item.setToolTipText("Módulo em desenvolvimento pela equipe");
        return item;
    }

    private static KeyStroke atalhoCtrl(int tecla) {
        return KeyStroke.getKeyStroke(tecla, InputEvent.CTRL_DOWN_MASK);
    }

    // ------------------------------------------------------------------ conteúdo

    private JComponent montarInicio() {
        JPanel inicio = new JPanel(new BorderLayout());
        JLabel texto = new JLabel("<html><div style='text-align:center'>"
                + "<h2>ParkControl - SGE</h2>"
                + "Use o menu <b>Movimentação</b> (Ctrl+M) para registrar entradas e saídas.<br><br>"
                + "Cadastros e relatórios estão em desenvolvimento."
                + "</div></html>", SwingConstants.CENTER);
        inicio.add(texto, BorderLayout.CENTER);
        return inicio;
    }

    private JComponent montarBarraStatus() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, barra.getBackground().darker()),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        rotuloAdmin.setFont(rotuloAdmin.getFont().deriveFont(Font.PLAIN));
        barra.add(rotuloAdmin, BorderLayout.WEST);
        barra.add(rotuloModulo, BorderLayout.EAST);
        return barra;
    }

    /**
     * Mostra o módulo com a chave informada, criando-o na primeira vez.
     * Os módulos abertos são descartados ao trocar de usuário.
     */
    public void abrirModulo(String chave, String titulo, Supplier<? extends JComponent> criador) {
        atualizarAdmin(contexto.getSessao().exigirAdministrador());
        modulosAbertos.computeIfAbsent(chave, k -> {
            JComponent painel = criador.get();
            area.add(painel, k);
            return painel;
        });
        cartoes.show(area, chave);
        rotuloModulo.setText(titulo);
        setTitle(TITULO + " - " + titulo);
    }

    public void abrirMovimentacao() {
        abrirModulo(MODULO_MOVIMENTACAO, "Movimentação",
                () -> new PainelMovimentacao(contexto.getMovimentacao()));
    }

    // ------------------------------------------------------------------ sessão

    /**
     * Pede login. Devolve {@code false} se o usuário cancelar.
     * Chamado na inicialização e em "Trocar usuário".
     */
    public boolean autenticar() {
        TelaLogin login = new TelaLogin(isVisible() ? this : null, contexto.getAutenticacao());
        return login.exibir().map(admin -> {
            atualizarAdmin(admin);
            return true;
        }).orElse(false);
    }

    private void atualizarAdmin(Administrador admin) {
        rotuloAdmin.setText("Administrador: " + admin.getNome() + " (" + admin.getLogin() + ")");
    }

    private void trocarUsuario() {
        contexto.getAutenticacao().sair();
        fecharModulos();
        rotuloAdmin.setText(" ");
        if (autenticar()) {
            abrirMovimentacao();
        } else {
            sair();
        }
    }

    private void fecharModulos() {
        for (JComponent painel : modulosAbertos.values()) {
            area.remove(painel); // dispara removeNotify: timers dos painéis param
        }
        modulosAbertos.clear();
        cartoes.show(area, CARTAO_INICIO);
        rotuloModulo.setText(" ");
        setTitle(TITULO);
        area.revalidate();
        area.repaint();
    }

    private void sair() {
        contexto.getAutenticacao().sair();
        dispose();
        System.exit(0);
    }
}
