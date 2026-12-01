package com.parkcontrol.sge.view;

import com.parkcontrol.sge.model.Configuracao;
import com.parkcontrol.sge.model.Estadia;
import com.parkcontrol.sge.service.CalculadoraTarifa;
import com.parkcontrol.sge.service.MovimentacaoService;
import com.parkcontrol.sge.service.Ocupacao;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Tela de movimentação (RF13-RF17): entrada por placa, saída por placa ou pela
 * lista, e lista de veículos estacionados com permanência e valor parcial.
 *
 * <p>Atalhos: Alt+E entrada, Alt+S saída por placa, Delete saída do selecionado,
 * F5 atualizar. A lista se atualiza sozinha a cada 30 segundos.</p>
 */
public class PainelMovimentacao extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int ATUALIZACAO_MS = 30_000;
    private static final Color COR_SUCESSO = new Color(0x1B6E20);
    private static final Color COR_ERRO = new Color(0xB3261E);

    private final transient MovimentacaoService movimentacao;

    private final JTextField campoPlaca = new JTextField(9);
    private final JButton botaoEntrada = new JButton("Registrar entrada");
    private final JButton botaoSaida = new JButton("Registrar saída");
    private final JButton botaoSaidaSelecionado = new JButton("Registrar saída do selecionado");
    private final JButton botaoAtualizar = new JButton("Atualizar (F5)");
    private final JLabel rotuloOcupacao = new JLabel(" ");
    private final JLabel rotuloLista = new JLabel("Veículos estacionados");
    private final JLabel rotuloStatus = new JLabel(" ");
    private final EstadiasTableModel modelo = new EstadiasTableModel();
    private final JTable tabela = new JTable(modelo);
    private final Timer temporizador;

    public PainelMovimentacao(MovimentacaoService movimentacao) {
        super(new BorderLayout(0, 10));
        this.movimentacao = movimentacao;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        add(montarTopo(), BorderLayout.NORTH);
        add(montarLista(), BorderLayout.CENTER);
        add(montarRodape(), BorderLayout.SOUTH);
        configurarAcoes();
        temporizador = new Timer(ATUALIZACAO_MS, e -> atualizar(false));
    }

    @Override
    public void addNotify() {
        super.addNotify();
        atualizar(false);
        temporizador.start();
        campoPlaca.requestFocusInWindow();
    }

    /** Para a atualização automática quando o painel sai da tela (por exemplo, ao trocar de usuário). */
    @Override
    public void removeNotify() {
        temporizador.stop();
        super.removeNotify();
    }

    // ------------------------------------------------------------------ montagem

    private JComponent montarTopo() {
        JPanel topo = new JPanel(new BorderLayout());

        JPanel operacao = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JLabel rotuloPlaca = new JLabel("Placa:");
        rotuloPlaca.setDisplayedMnemonic(KeyEvent.VK_P);
        rotuloPlaca.setLabelFor(campoPlaca);
        campoPlaca.setFont(campoPlaca.getFont().deriveFont(Font.BOLD, campoPlaca.getFont().getSize2D() + 4f));
        campoPlaca.setToolTipText("ABC1234 ou ABC1D23");
        FiltroPlaca.aplicar(campoPlaca);
        botaoEntrada.setMnemonic(KeyEvent.VK_E);
        botaoSaida.setMnemonic(KeyEvent.VK_S);
        operacao.add(rotuloPlaca);
        operacao.add(campoPlaca);
        operacao.add(botaoEntrada);
        operacao.add(botaoSaida);
        topo.add(operacao, BorderLayout.WEST);

        rotuloOcupacao.setFont(rotuloOcupacao.getFont().deriveFont(Font.BOLD));
        topo.add(rotuloOcupacao, BorderLayout.EAST);
        return topo;
    }

    private JComponent montarLista() {
        JPanel painel = new JPanel(new BorderLayout(0, 6));
        JPanel cabecalho = new JPanel(new BorderLayout());
        rotuloLista.setFont(rotuloLista.getFont().deriveFont(Font.BOLD, rotuloLista.getFont().getSize2D() + 1f));
        cabecalho.add(rotuloLista, BorderLayout.CENTER); // CENTER ocupa a largura livre: o contador nunca é cortado
        cabecalho.add(botaoAtualizar, BorderLayout.EAST);
        painel.add(cabecalho, BorderLayout.NORTH);

        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setAutoCreateRowSorter(true);
        tabela.setFillsViewportHeight(true);
        tabela.setRowHeight(tabela.getRowHeight() + 6);
        tabela.getTableHeader().setReorderingAllowed(false);
        int[] larguras = {150, 80, 150, 70, 160, 140, 100, 100};
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return painel;
    }

    private JComponent montarRodape() {
        JPanel rodape = new JPanel();
        rodape.setLayout(new BoxLayout(rodape, BoxLayout.X_AXIS));
        rotuloStatus.setFont(rotuloStatus.getFont().deriveFont(Font.BOLD));
        rodape.add(rotuloStatus);
        rodape.add(Box.createHorizontalGlue());
        botaoSaidaSelecionado.setEnabled(false);
        rodape.add(botaoSaidaSelecionado);
        return rodape;
    }

    private void configurarAcoes() {
        botaoEntrada.addActionListener(e -> registrarEntrada());
        botaoSaida.addActionListener(e -> registrarSaidaPorPlaca());
        botaoSaidaSelecionado.addActionListener(e -> registrarSaidaSelecionada());
        botaoAtualizar.addActionListener(e -> atualizar(true));
        tabela.getSelectionModel().addListSelectionListener(
                e -> botaoSaidaSelecionado.setEnabled(tabela.getSelectedRow() >= 0));
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tabela.getSelectedRow() >= 0) {
                    registrarSaidaSelecionada();
                }
            }
        });

        registrarAtalho(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "atualizar", () -> atualizar(true));
        tabela.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "saida");
        tabela.getActionMap().put("saida", acao(this::registrarSaidaSelecionada));
    }

    private void registrarAtalho(KeyStroke tecla, String nome, Runnable acao) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(tecla, nome);
        getActionMap().put(nome, acao(acao));
    }

    private static AbstractAction acao(Runnable r) {
        return new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                r.run();
            }
        };
    }

    // ------------------------------------------------------------------ operações

    private void registrarEntrada() {
        String placa = campoPlaca.getText();
        habilitarOperacoes(false);
        ExecutorUi.executar(this, () -> movimentacao.registrarEntrada(placa), estadia -> {
            status(true, "Entrada registrada: " + estadia.getVeiculo().getPlaca() + " às "
                    + Formatos.hora(estadia.getEntrada()) + " - ticket " + estadia.getTicket());
            campoPlaca.setText("");
            atualizar(false);
        }, this::falhou, this::reabilitar);
    }

    private void registrarSaidaPorPlaca() {
        String placa = campoPlaca.getText();
        habilitarOperacoes(false);
        ExecutorUi.executar(this, () -> movimentacao.registrarSaidaPorPlaca(placa), estadia -> {
            campoPlaca.setText("");
            saidaConcluida(estadia);
        }, this::falhou, this::reabilitar);
    }

    private void registrarSaidaSelecionada() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            return;
        }
        Estadia selecionada = modelo.getEstadia(tabela.convertRowIndexToModel(linha));
        int resposta = JOptionPane.showConfirmDialog(this,
                "Registrar a saída do veículo " + selecionada.getVeiculo().getPlaca() + "?",
                "Confirmar saída", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }
        habilitarOperacoes(false);
        ExecutorUi.executar(this, () -> movimentacao.registrarSaida(selecionada.getId()),
                this::saidaConcluida, this::falhou, this::reabilitar);
    }

    private void saidaConcluida(Estadia e) {
        status(true, "Saída registrada: " + e.getVeiculo().getPlaca() + " - "
                + Formatos.moeda(e.getValorCobrado()));
        atualizar(false);
        JOptionPane.showMessageDialog(this,
                "Placa: " + e.getVeiculo().getPlaca() + "  (" + e.getVeiculo().getMarca() + " " + e.getVeiculo().getModelo() + ")"
                        + "\nTicket: " + e.getTicket()
                        + "\nEntrada: " + Formatos.dataHora(e.getEntrada())
                        + "\nSaída: " + Formatos.dataHora(e.getSaida())
                        + "\nPermanência: " + CalculadoraTarifa.formatarTempo(e.getTempoTotalMinutos())
                        + "\n\nValor a pagar: " + Formatos.moeda(e.getValorCobrado()),
                "Saída registrada", JOptionPane.INFORMATION_MESSAGE);
        campoPlaca.requestFocusInWindow();
    }

    private void falhou(Throwable erro) {
        status(false, ExecutorUi.mensagem(erro).lines().findFirst().orElse(""));
        ExecutorUi.mostrarErro(this, erro);
        campoPlaca.requestFocusInWindow();
        campoPlaca.selectAll();
    }

    /**
     * Recarrega lista e ocupação do banco.
     *
     * @param mostrarErros se {@code false} (atualização automática), falhas aparecem só na linha de status
     */
    public void atualizar(boolean mostrarErros) {
        botaoAtualizar.setEnabled(false);
        ExecutorUi.executar(this, this::carregar, this::exibir,
                erro -> {
                    status(false, "Não foi possível atualizar a lista: "
                            + ExecutorUi.mensagem(erro).lines().findFirst().orElse(""));
                    if (mostrarErros) {
                        ExecutorUi.mostrarErro(this, erro);
                    }
                },
                () -> botaoAtualizar.setEnabled(true));
    }

    private Dados carregar() {
        return new Dados(movimentacao.listarEstacionados(), movimentacao.consultarOcupacao(),
                movimentacao.consultarConfiguracao(), movimentacao.agora());
    }

    private void exibir(Dados d) {
        Long selecionado = selecionadoId();
        modelo.atualizar(d.estadias, d.configuracao, d.agora);
        rotuloLista.setText("Veículos estacionados (" + d.estadias.size() + ")");
        rotuloOcupacao.setText("Capacidade: " + d.ocupacao.getCapacidade()
                + "   |   Ocupadas: " + d.ocupacao.getOcupadas()
                + "   |   Livres: " + d.ocupacao.getLivres());
        rotuloOcupacao.setForeground(d.ocupacao.isLotado() ? COR_ERRO : getForeground());
        reselecionar(selecionado);
    }

    private Long selecionadoId() {
        int linha = tabela.getSelectedRow();
        return linha < 0 ? null : modelo.getEstadia(tabela.convertRowIndexToModel(linha)).getId();
    }

    private void reselecionar(Long id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < modelo.getRowCount(); i++) {
            if (id.equals(modelo.getEstadia(i).getId())) {
                int linhaVisivel = tabela.convertRowIndexToView(i);
                tabela.getSelectionModel().setSelectionInterval(linhaVisivel, linhaVisivel);
                return;
            }
        }
    }

    private void status(boolean sucesso, String texto) {
        rotuloStatus.setForeground(sucesso ? COR_SUCESSO : COR_ERRO);
        rotuloStatus.setText(texto);
    }

    private void habilitarOperacoes(boolean ativo) {
        botaoEntrada.setEnabled(ativo);
        botaoSaida.setEnabled(ativo);
        botaoSaidaSelecionado.setEnabled(ativo && tabela.getSelectedRow() >= 0);
    }

    private void reabilitar() {
        habilitarOperacoes(true);
    }

    /** Resultado de uma recarga, montado fora da thread da interface. */
    private static final class Dados {
        final List<Estadia> estadias;
        final Ocupacao ocupacao;
        final Configuracao configuracao;
        final LocalDateTime agora;

        Dados(List<Estadia> estadias, Ocupacao ocupacao, Configuracao configuracao, LocalDateTime agora) {
            this.estadias = estadias;
            this.ocupacao = ocupacao;
            this.configuracao = configuracao;
            this.agora = agora;
        }
    }
}
