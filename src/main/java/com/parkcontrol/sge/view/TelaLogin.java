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
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.Optional;

/** Login de administrador (RNF05). Diálogo modal: só libera o sistema após autenticar. */
public class TelaLogin extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final Color COR_ERRO = new Color(0xB3261E);

    private final transient AutenticacaoService autenticacao;
    private final JTextField campoLogin = new JTextField(18);
    private final JPasswordField campoSenha = new JPasswordField(18);
    private final JLabel mensagem = new JLabel(" ");
    private final JButton botaoEntrar = new JButton("Entrar");
    private final JButton botaoCancelar = new JButton("Cancelar");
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

    private JPanel montarConteudo() {
        JPanel painel = new JPanel(new BorderLayout(0, 12));
        painel.setBorder(BorderFactory.createEmptyBorder(18, 22, 14, 22));

        JLabel titulo = new JLabel("Sistema de Gerenciamento de Estacionamento");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, titulo.getFont().getSize2D() + 3f));
        painel.add(titulo, BorderLayout.NORTH);

        JPanel campos = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 0, 4, 8);
        c.anchor = GridBagConstraints.LINE_START;

        JLabel rotuloLogin = new JLabel("Login:");
        rotuloLogin.setDisplayedMnemonic(KeyEvent.VK_L);
        rotuloLogin.setLabelFor(campoLogin);
        JLabel rotuloSenha = new JLabel("Senha:");
        rotuloSenha.setDisplayedMnemonic(KeyEvent.VK_S);
        rotuloSenha.setLabelFor(campoSenha);

        c.gridx = 0; c.gridy = 0; campos.add(rotuloLogin, c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; campos.add(campoLogin, c);
        c.gridx = 0; c.gridy = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0; campos.add(rotuloSenha, c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; campos.add(campoSenha, c);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; campos.add(mensagem, c);
        mensagem.setForeground(COR_ERRO);
        painel.add(campos, BorderLayout.CENTER);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.add(botaoCancelar);
        botoes.add(botaoEntrar);
        painel.add(botoes, BorderLayout.SOUTH);
        return painel;
    }

    private void entrar() {
        String login = campoLogin.getText();
        char[] senha = campoSenha.getPassword();
        habilitar(false);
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
