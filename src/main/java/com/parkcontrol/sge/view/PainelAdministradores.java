
package com.parkcontrol.sge.view;

import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.service.AdministradorService;
import com.parkcontrol.sge.service.Sessao;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JPasswordField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class PainelAdministradores extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient AdministradorService administradorService;
    private final transient Sessao sessao;
    private final transient Runnable aoEditarProprio;

    private final JTable tabela;
    private final DefaultTableModel modelo;

    private final JButton botaoEditar;
    private final JButton botaoExcluir;
    private final JButton botaoCadastrar;
    private boolean operacaoEmAndamento;

    /** @param aoEditarProprio chamado na thread da interface quando o administrador logado altera os próprios dados */
    public PainelAdministradores(
            AdministradorService administradorService,
            Sessao sessao,
            Runnable aoEditarProprio) {

        super(new BorderLayout(0, 16));

        this.administradorService = administradorService;
        this.sessao = sessao;
        this.aoEditarProprio = aoEditarProprio;

        setBackground(Tema.FUNDO);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        modelo = new DefaultTableModel(
                new Object[]{"ID", "Nome", "CPF", "E-mail", "Login"}, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabela = new JTable(modelo);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setRowHeight(34);
        tabela.setFont(Tema.FONTE);
        tabela.getTableHeader().setFont(Tema.FONTE_NEGRITO);

        botaoEditar = Tema.criarBotaoSecundario("Editar meus dados");
        botaoExcluir = Tema.criarBotaoSecundario("Excluir administrador");
        botaoCadastrar = Tema.criarBotaoPrimario("Cadastrar administrador");

        add(montarTopo(), BorderLayout.NORTH);
        add(montarTabela(), BorderLayout.CENTER);

        configurarAcoes();
        atualizarEstadoBotoes();
        carregarAdministradores();
    }

    private JPanel montarTopo() {

        JPanel painel = new JPanel(new BorderLayout(0, 12));
        painel.setOpaque(false);

        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 5));
        textos.setOpaque(false);

        textos.add(Tema.criarTituloPagina("Administradores"));
        textos.add(Tema.criarTextoSecundario(
                "Gerencie os administradores cadastrados no sistema."));

        botaoCadastrar.addActionListener(e -> cadastrarAdministrador());

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botoes.setOpaque(false);

        botoes.add(botaoCadastrar);
        botoes.add(botaoEditar);
        botoes.add(botaoExcluir);

        painel.add(textos, BorderLayout.NORTH);
        painel.add(botoes, BorderLayout.SOUTH);

        return painel;
    }

    private JPanel montarTabela() {

        JPanel card = Tema.criarCard(new BorderLayout(0, 12));

        card.add(Tema.criarTitulo("Administradores cadastrados"),
                BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(tabela);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Tema.CARD);

        card.add(scroll, BorderLayout.CENTER);

        return card;
    }

    private void configurarAcoes() {

        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                atualizarEstadoBotoes();
            }
        });

        botaoEditar.addActionListener(e -> editarAdministrador());
        botaoExcluir.addActionListener(e -> excluirAdministrador());
    }

    private void carregarAdministradores() {

        ExecutorUi.executar(
                this,
                administradorService::listarTodos,
                this::atualizarTabela
        );
    }

    private void atualizarTabela(List<Administrador> administradores) {

        modelo.setRowCount(0);

        for (Administrador admin : administradores) {
            modelo.addRow(new Object[]{
                    admin.getId(),
                    admin.getNome(),
                    admin.getCpf(),
                    admin.getEmail(),
                    admin.getLogin()
            });
        }

        atualizarEstadoBotoes();
    }

    private Administrador administradorSelecionado() {

        int linha = tabela.getSelectedRow();

        if (linha == -1) {
            return null;
        }

        linha = tabela.convertRowIndexToModel(linha);

        return new Administrador(
                (Long) modelo.getValueAt(linha, 0),
                (String) modelo.getValueAt(linha, 1),
                (String) modelo.getValueAt(linha, 2),
                (String) modelo.getValueAt(linha, 3),
                (String) modelo.getValueAt(linha, 4),
                null);
    }

    private void atualizarEstadoBotoes() {

        if (operacaoEmAndamento) {
            botaoCadastrar.setEnabled(false);
            botaoEditar.setEnabled(false);
            botaoExcluir.setEnabled(false);
            return;
        }

        botaoCadastrar.setEnabled(true);

        Administrador selecionado = administradorSelecionado();

        if (selecionado == null) {
            botaoEditar.setEnabled(false);
            botaoExcluir.setEnabled(false);
            return;
        }

        Long idAutenticado = sessao.exigirAdministrador().getId();

        boolean eProprioAdministrador =
                Objects.equals(selecionado.getId(), idAutenticado);

        botaoEditar.setEnabled(eProprioAdministrador);
        botaoExcluir.setEnabled(!eProprioAdministrador);
    }

    private void cadastrarAdministrador() {

        JTextField nome = new JTextField(20);
        JTextField cpf = new JTextField(20);
        JTextField email = new JTextField(20);
        JTextField login = new JTextField(20);

        JPasswordField senha = new JPasswordField(20);
        JPasswordField confirmarSenha = new JPasswordField(20);

        JPanel formulario = new JPanel(new GridLayout(0, 2, 10, 10));

        adicionarCampo(formulario, "Nome:", nome);
        adicionarCampo(formulario, "CPF:", cpf);
        adicionarCampo(formulario, "E-mail:", email);
        adicionarCampo(formulario, "Login:", login);
        adicionarCampo(formulario, "Senha:", senha);
        adicionarCampo(formulario, "Confirmar senha:", confirmarSenha);

        int opcao = JOptionPane.showConfirmDialog(
                this,
                formulario,
                "Cadastrar administrador",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (opcao != JOptionPane.OK_OPTION) {
            return;
        }

        char[] senhaDigitada = senha.getPassword();
        char[] confirmacao = confirmarSenha.getPassword();

        if (!Arrays.equals(senhaDigitada, confirmacao)) {
            Arrays.fill(senhaDigitada, '\0');
            Arrays.fill(confirmacao, '\0');

            JOptionPane.showMessageDialog(
                    this,
                    "As senhas não coincidem.",
                    "Atenção",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        Arrays.fill(confirmacao, '\0');

        String nomeValor = nome.getText();
        String cpfValor = cpf.getText();
        String emailValor = email.getText();
        String loginValor = login.getText();
        iniciarOperacao();

        ExecutorUi.executar(
                this,
                () -> {
                    long id = administradorService.cadastrar(
                            nomeValor,
                            cpfValor,
                            emailValor,
                            loginValor,
                            senhaDigitada
                    );
                    return id;
                },
                id -> {
                    JOptionPane.showMessageDialog(
                            this,
                            "Administrador cadastrado com sucesso!",
                            "Sucesso",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    carregarAdministradores();
                },
                erro -> ExecutorUi.mostrarErro(this, erro),
                this::finalizarOperacao
        );
    }

    private void editarAdministrador() {

        Administrador admin = administradorSelecionado();

        if (admin == null) {
            return;
        }

        JTextField nome = new JTextField(admin.getNome(), 20);
        JTextField cpf = new JTextField(admin.getCpf(), 20);
        JTextField email = new JTextField(admin.getEmail(), 20);
        JTextField login = new JTextField(admin.getLogin(), 20);

        JPanel formulario = new JPanel(new GridLayout(0, 2, 10, 10));

        adicionarCampo(formulario, "Nome:", nome);
        adicionarCampo(formulario, "CPF:", cpf);
        adicionarCampo(formulario, "E-mail:", email);
        adicionarCampo(formulario, "Login:", login);

        int opcao = JOptionPane.showConfirmDialog(
                this,
                formulario,
                "Editar meus dados",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (opcao != JOptionPane.OK_OPTION) {
            return;
        }

        String nomeValor = nome.getText();
        String cpfValor = cpf.getText();
        String emailValor = email.getText();
        String loginValor = login.getText();
        iniciarOperacao();

        ExecutorUi.executar(
                this,
                () -> {
                    administradorService.editar(
                            admin.getId(),
                            nomeValor,
                            cpfValor,
                            emailValor,
                            loginValor
                    );
                    return null;
                },
                resultado -> {
                    aoEditarProprio.run();
                    JOptionPane.showMessageDialog(
                            this,
                            "Dados atualizados com sucesso!",
                            "Sucesso",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    carregarAdministradores();
                },
                erro -> ExecutorUi.mostrarErro(this, erro),
                this::finalizarOperacao
        );
    }

    private void excluirAdministrador() {

        Administrador admin = administradorSelecionado();

        if (admin == null) {
            return;
        }

        int opcao = JOptionPane.showConfirmDialog(
                this,
                "Deseja realmente excluir o administrador "
                        + admin.getNome() + "?",
                "Confirmar exclusão",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (opcao != JOptionPane.YES_OPTION) {
            return;
        }

        iniciarOperacao();

        ExecutorUi.executar(
                this,
                () -> {
                    administradorService.excluir(admin.getId());
                    return null;
                },
                resultado -> {
                    JOptionPane.showMessageDialog(
                            this,
                            "Administrador excluído com sucesso!",
                            "Sucesso",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    carregarAdministradores();
                },
                erro -> ExecutorUi.mostrarErro(this, erro),
                this::finalizarOperacao
        );
    }

    private void iniciarOperacao() {
        operacaoEmAndamento = true;
        atualizarEstadoBotoes();
    }

    private void finalizarOperacao() {
        operacaoEmAndamento = false;
        atualizarEstadoBotoes();
    }

    private void adicionarCampo(
            JPanel formulario,
            String rotulo,
            java.awt.Component campo) {

        formulario.add(new JLabel(rotulo));
        formulario.add(campo);
    }
}
