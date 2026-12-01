package com.parkcontrol.sge.view;

import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.service.AutenticacaoService;
import com.parkcontrol.sge.service.RegraNegocioException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.Optional;

/** Login de administrador (RNF05). Diálogo modal: só libera o sistema após autenticar. */
public class TelaLogin extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient AutenticacaoService autenticacao;
    private final JTextField campoLogin = new JTextField();
    private final JPasswordField campoSenha = new JPasswordField();
    private final JLabel mensagem = new JLabel(" ");
    private final JButton botaoEntrar = Tema.criarBotaoPrimario("Entrar");
    private final JButton botaoCancelar = Tema.criarBotaoSecundario("Cancelar");
    private transient Administrador autenticado;

    public TelaLogin(Window dono, AutenticacaoService autenticacao) {
        super(dono, "ParkControl SGE - Login", ModalityType.APPLICATION_MODAL);
        this.autenticacao = autenticacao;
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(montarConteudo());
        getRootPane().setDefaultButton(botaoEntrar);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        botaoEntrar.addActionListener(e -> entrar());
        botaoCancelar.addActionListener(e -> dispose());
        pack();
        setLocationRelativeTo(dono);
    }

    /** Mostra o diálogo e espera; devolve o administrador autenticado, ou vazio se cancelado. */
    public Optional<Administrador> exibir() {
        autenticado = null;
        campoSenha.setText("");
        mensagem.setText(" ");
        setVisible(true); // bloqueia até fechar (modal)
        return Optional.ofNullable(autenticado);
    }

    /** Fundo da tela com um card central: marca, campos e botões. */
    private JPanel montarConteudo() {
        JPanel fundo = new JPanel(new GridBagLayout());
        fundo.setBackground(Tema.FUNDO);
        fundo.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        JPanel card = Tema.criarCard(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(28, 30, 26, 30));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.anchor = GridBagConstraints.LINE_START;

        JLabel marca = Tema.criarMarca(Tema.FONTE_MARCA.deriveFont(26f), Tema.CABECALHO);
        c.gridy = 0; c.insets = new Insets(0, 0, 2, 0); card.add(marca, c);
        c.gridy = 1; c.insets = new Insets(0, 0, 22, 0);
        card.add(Tema.criarTextoSecundario("Sistema de Gerenciamento de Estacionamento"), c);

        c.gridy = 2; c.insets = new Insets(0, 0, 4, 0); card.add(Tema.criarTitulo("Acesso do administrador"), c);
        c.gridy = 3; c.insets = new Insets(0, 0, 18, 0);
        card.add(Tema.criarTextoSecundario("Entre com o seu login para registrar entradas e saídas."), c);

        JLabel rotuloLogin = Tema.criarRotuloCampo("Login");
        rotuloLogin.setDisplayedMnemonic(KeyEvent.VK_L);
        rotuloLogin.setLabelFor(campoLogin);
        JLabel rotuloSenha = Tema.criarRotuloCampo("Senha");
        rotuloSenha.setDisplayedMnemonic(KeyEvent.VK_S);
        rotuloSenha.setLabelFor(campoSenha);
        Tema.definirDica(campoLogin, "seu login");
        tamanho(campoLogin, 340);
        tamanho(campoSenha, 340);

        c.gridy = 4; c.insets = new Insets(0, 0, 6, 0); card.add(rotuloLogin, c);
        c.gridy = 5; c.insets = new Insets(0, 0, 14, 0); card.add(campoLogin, c);
        c.gridy = 6; c.insets = new Insets(0, 0, 6, 0); card.add(rotuloSenha, c);
        c.gridy = 7; c.insets = new Insets(0, 0, 8, 0); card.add(campoSenha, c);

        mensagem.setForeground(Tema.ERRO);
        mensagem.setFont(Tema.FONTE_NEGRITO.deriveFont(12f));
        c.gridy = 8; c.insets = new Insets(0, 0, 10, 0); card.add(mensagem, c);

        JPanel botoes = new JPanel(new GridLayout(1, 2, 10, 0));
        botoes.setOpaque(false);
        botoes.add(botaoCancelar);
        botoes.add(botaoEntrar);
        tamanho(botaoEntrar, 0);
        tamanho(botaoCancelar, 0);
        c.gridy = 9; c.insets = new Insets(0, 0, 0, 0); card.add(botoes, c);

        fundo.add(card);
        return fundo;
    }

    private static void tamanho(JComponent campo, int larguraMinima) {
        Dimension d = campo.getPreferredSize();
        campo.setPreferredSize(new Dimension(Math.max(d.width, larguraMinima), Math.max(d.height, 38)));
    }

    private void entrar() {
        String login = campoLogin.getText();
        char[] senha = campoSenha.getPassword();
        habilitar(false);
        mensagem.setForeground(Tema.TEXTO_SECUNDARIO);
        mensagem.setText("Verificando...");
        ExecutorUi.executar(this,
                () -> autenticacao.entrar(login, senha),
                admin -> {
                    autenticado = admin;
                    dispose();
                },
                erro -> {
                    Arrays.fill(senha, '\0');
                    campoSenha.setText("");
                    mensagem.setForeground(Tema.ERRO);
                    mensagem.setText(erro instanceof RegraNegocioException
                            ? erro.getMessage() : ExecutorUi.mensagem(erro).lines().findFirst().orElse(""));
                    if (!(erro instanceof RegraNegocioException)) {
                        ExecutorUi.mostrarErro(this, erro);
                    }
                    campoSenha.requestFocusInWindow();
                },
                () -> habilitar(true));
    }

    private void habilitar(boolean ativo) {
        campoLogin.setEnabled(ativo);
        campoSenha.setEnabled(ativo);
        botaoEntrar.setEnabled(ativo);
        botaoCancelar.setEnabled(ativo);
    }
}
