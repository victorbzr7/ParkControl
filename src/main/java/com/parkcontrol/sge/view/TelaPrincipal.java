package com.parkcontrol.sge.view;

import com.parkcontrol.sge.model.Administrador;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GridBagLayout;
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
    private final JLabel rotuloAdminDetalhe = new JLabel(" ");

    public TelaPrincipal(ContextoAplicacao contexto) {
        super(TITULO);
        this.contexto = contexto;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setJMenuBar(montarMenu());
        area.setBackground(Tema.FUNDO);
        area.add(montarInicio(), CARTAO_INICIO);
        getContentPane().setBackground(Tema.FUNDO);
        getContentPane().add(montarCabecalho(), BorderLayout.NORTH);
        getContentPane().add(area, BorderLayout.CENTER);
        pack();
        setSize(1240, 820);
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
        cadastros.add(item("Administradores", KeyEvent.VK_A, null,
                () -> abrirModulo("administradores", "Administradores",
                        () -> new PainelAdministradores(
                                contexto.getAdministrador(),
                                contexto.getSessao(),
                                () -> contexto.getSessao().getAdministrador().ifPresent(this::atualizarAdmin)
                        ))));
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
        Tema.estilizarMenuCabecalho(menu);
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

    /** Tela exibida quando nenhum módulo está aberto. */
    private JComponent montarInicio() {
        JPanel inicio = new JPanel(new GridBagLayout());
        inicio.setBackground(Tema.FUNDO);
        JPanel card = Tema.criarCard(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(28, 36, 28, 36));
        card.add(Tema.criarTitulo("Bem-vindo ao ParkControl"), BorderLayout.NORTH);
        card.add(Tema.criarTextoSecundario("<html>Use o menu <b>Movimentação</b> (Ctrl+M) para registrar entradas e saídas."
                + "<br>O módulo de administradores já está disponível.</html>"), BorderLayout.CENTER);
        inicio.add(card);
        return inicio;
    }

    /** Faixa escura com a marca e o administrador logado. */
    private JComponent montarCabecalho() {
        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.setBackground(Tema.CABECALHO);
        cabecalho.setBorder(new EmptyBorder(14, 28, 14, 22));

        JPanel marca = new JPanel(new BorderLayout(10, 0));
        marca.setOpaque(false);
        marca.add(Tema.criarMarca(Tema.FONTE_MARCA, Tema.CABECALHO_TEXTO), BorderLayout.WEST);
        JLabel sistema = new JLabel("Sistema de Gerenciamento de Estacionamento");
        sistema.setFont(Tema.FONTE_PEQUENA);
        sistema.setForeground(Tema.CABECALHO_TEXTO_SECUNDARIO);
        marca.add(sistema, BorderLayout.CENTER);
        cabecalho.add(marca, BorderLayout.WEST);

        JPanel admin = new JPanel(new BorderLayout(0, 2));
        admin.setOpaque(false);
        rotuloAdmin.setFont(Tema.FONTE_NEGRITO);
        rotuloAdmin.setForeground(Tema.CABECALHO_TEXTO);
        rotuloAdmin.setHorizontalAlignment(SwingConstants.RIGHT);
        // folga à direita, dentro do rótulo: o negrito alinhado à direita nunca é cortado
        rotuloAdmin.setBorder(new EmptyBorder(0, 0, 0, 6));
        rotuloAdminDetalhe.setBorder(new EmptyBorder(0, 0, 0, 6));
        rotuloAdminDetalhe.setFont(Tema.FONTE_PEQUENA);
        rotuloAdminDetalhe.setForeground(Tema.CABECALHO_TEXTO_SECUNDARIO);
        rotuloAdminDetalhe.setHorizontalAlignment(SwingConstants.RIGHT);
        admin.add(rotuloAdmin, BorderLayout.NORTH);
        admin.add(rotuloAdminDetalhe, BorderLayout.SOUTH);
        cabecalho.add(admin, BorderLayout.EAST);
        return cabecalho;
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
        rotuloAdmin.setText(admin.getNome());
        rotuloAdminDetalhe.setText("Administrador logado \u00B7 " + admin.getLogin());
    }

    private void trocarUsuario() {
        contexto.getAutenticacao().sair();
        fecharModulos();
        rotuloAdmin.setText(" ");
        rotuloAdminDetalhe.setText(" ");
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
