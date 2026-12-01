package com.parkcontrol.sge.view;

import com.parkcontrol.sge.model.Configuracao;
import com.parkcontrol.sge.model.Estadia;
import com.parkcontrol.sge.service.CalculadoraTarifa;
import com.parkcontrol.sge.service.MovimentacaoService;
import com.parkcontrol.sge.service.Ocupacao;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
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
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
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

    private final transient MovimentacaoService movimentacao;

    private final JTextField campoPlaca = new JTextField(9);
    private final JButton botaoEntrada = Tema.criarBotaoPrimario("Registrar entrada");
    private final JButton botaoSaida = Tema.criarBotaoSecundario("Registrar saída");
    private final JButton botaoSaidaSelecionado = Tema.criarBotaoSecundario("Registrar saída do selecionado");
    private final JButton botaoAtualizar = Tema.criarBotaoSecundario("Atualizar (F5)");
    private final Indicador indicadorCapacidade = new Indicador("Capacidade total");
    private final Indicador indicadorOcupadas = new Indicador("Vagas ocupadas");
    private final Indicador indicadorLivres = new Indicador("Vagas livres");
    private final JLabel rotuloLista = Tema.criarTitulo("Veículos estacionados");
    private final JLabel rotuloStatus = new JLabel(" ");
    private final EstadiasTableModel modelo = new EstadiasTableModel();
    private final JTable tabela = new JTable(modelo);
    private final Timer temporizador;

    public PainelMovimentacao(MovimentacaoService movimentacao) {
        super(new BorderLayout(0, 16));
        this.movimentacao = movimentacao;
        setBackground(Tema.FUNDO);
        setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));
        add(montarTopo(), BorderLayout.NORTH);
        add(montarLista(), BorderLayout.CENTER);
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

    /** Título da tela, cards de ocupação e painel de entrada/saída. */
    private JComponent montarTopo() {
        JPanel topo = new JPanel();
        topo.setOpaque(false);
        topo.setLayout(new BoxLayout(topo, BoxLayout.Y_AXIS));
        topo.add(alinhado(montarCabecalho()));
        topo.add(espaco(16));
        topo.add(alinhado(montarIndicadores()));
        topo.add(espaco(16));
        topo.add(alinhado(montarOperacao()));
        return topo;
    }

    private JComponent montarCabecalho() {
        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.setOpaque(false);
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(alinhado(Tema.criarRotuloSecao("Controle de movimentação")));
        textos.add(espaco(4));
        textos.add(alinhado(Tema.criarTituloPagina("Entrada e saída de veículos")));
        textos.add(espaco(2));
        textos.add(alinhado(Tema.criarTextoSecundario(
                "Registre entradas e saídas pela placa e acompanhe os veículos no pátio.")));
        cabecalho.add(textos, BorderLayout.CENTER);
        JPanel direita = new JPanel(new GridBagLayout()); // centraliza o botão na vertical
        direita.setOpaque(false);
        direita.add(botaoAtualizar);
        cabecalho.add(direita, BorderLayout.EAST);
        return cabecalho;
    }

    private JComponent montarIndicadores() {
        JPanel cards = new JPanel(new GridLayout(1, 3, 16, 0));
        cards.setOpaque(false);
        cards.add(indicadorCapacidade.card);
        cards.add(indicadorOcupadas.card);
        cards.add(indicadorLivres.card);
        return cards;
    }

    private JComponent montarOperacao() {
        JPanel card = Tema.criarCard(new BorderLayout(24, 0));

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(alinhado(Tema.criarTitulo("Registrar entrada ou saída")));
        textos.add(espaco(4));
        textos.add(alinhado(Tema.criarTextoSecundario("Digite a placa de um veículo cadastrado (ABC1234 ou ABC1D23).")));
        textos.add(espaco(8));
        rotuloStatus.setFont(Tema.FONTE_NEGRITO);
        textos.add(alinhado(rotuloStatus));
        card.add(textos, BorderLayout.CENTER);

        JPanel operacao = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        operacao.setOpaque(false);
        JLabel rotuloPlaca = Tema.criarRotuloCampo("Placa");
        rotuloPlaca.setDisplayedMnemonic(KeyEvent.VK_P);
        rotuloPlaca.setLabelFor(campoPlaca);
        Tema.fonteQuandoPreenchido(campoPlaca, Tema.FONTE_PLACA); // dica sem negrito; placa digitada em negrito
        campoPlaca.setToolTipText("ABC1234 ou ABC1D23");
        Tema.definirDica(campoPlaca, "ABC1D23");
        campoPlaca.setPreferredSize(new Dimension(150, 42));
        FiltroPlaca.aplicar(campoPlaca);
        botaoEntrada.setMnemonic(KeyEvent.VK_E);
        botaoSaida.setMnemonic(KeyEvent.VK_S);
        botaoEntrada.setPreferredSize(new Dimension(170, 42));
        botaoSaida.setPreferredSize(new Dimension(160, 42));
        operacao.add(rotuloPlaca);
        operacao.add(campoPlaca);
        operacao.add(botaoEntrada);
        operacao.add(botaoSaida);
        JPanel centralizado = new JPanel(new GridBagLayout());
        centralizado.setOpaque(false);
        centralizado.add(operacao);
        card.add(centralizado, BorderLayout.EAST);
        return card;
    }

    /** Card com a tabela de estacionados (linhas zebradas pelo tema). */
    private JComponent montarLista() {
        JPanel card = Tema.criarCard(new BorderLayout(0, 12));
        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.setOpaque(false);
        cabecalho.add(rotuloLista, BorderLayout.CENTER); // CENTER ocupa a largura livre: o contador nunca é cortado
        botaoSaidaSelecionado.setEnabled(false);
        cabecalho.add(botaoSaidaSelecionado, BorderLayout.EAST);
        card.add(cabecalho, BorderLayout.NORTH);

        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setAutoCreateRowSorter(true);
        tabela.setFillsViewportHeight(true);
        tabela.getTableHeader().setReorderingAllowed(false);
        tabela.getTableHeader().setFont(Tema.FONTE_NEGRITO.deriveFont(12f));
        if (tabela.getTableHeader().getDefaultRenderer() instanceof JLabel) {
            ((JLabel) tabela.getTableHeader().getDefaultRenderer()).setHorizontalAlignment(JLabel.LEADING);
        }
        int[] larguras = {150, 80, 150, 70, 160, 140, 100, 100};
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.BORDA));
        rolagem.getViewport().setBackground(Tema.CARD);
        card.add(rolagem, BorderLayout.CENTER);
        card.add(Tema.criarTextoSecundario(
                "Duplo clique ou Delete na linha registra a saída. A lista se atualiza a cada 30 segundos."),
                BorderLayout.SOUTH);
        return card;
    }

    private static JComponent alinhado(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    private static JComponent espaco(int altura) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        Dimension d = new Dimension(0, altura);
        p.setPreferredSize(d);
        p.setMinimumSize(d);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, altura));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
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
        Ocupacao o = d.ocupacao;
        int percentual = o.getCapacidade() == 0 ? 0 : Math.round(100f * o.getOcupadas() / o.getCapacidade());
        indicadorCapacidade.mostrar(o.getCapacidade(), "vagas no estacionamento", Tema.NUMERO);
        indicadorOcupadas.mostrar(o.getOcupadas(), percentual + "% da capacidade", Tema.TEXTO_SECUNDARIO);
        indicadorLivres.mostrar(o.getLivres(), o.isLotado() ? "Estacionamento lotado" : "disponíveis para entrada",
                o.isLotado() ? Tema.ERRO : Tema.SUCESSO);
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
        rotuloStatus.setForeground(sucesso ? Tema.SUCESSO : Tema.ERRO);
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

    /** Card de ocupação: rótulo, número grande e uma linha de detalhe. */
    private static final class Indicador {
        final JPanel card = Tema.criarCard(new BorderLayout(0, 4));
        private final JLabel numero = new JLabel("–");
        private final JLabel detalhe = Tema.criarTextoSecundario(" ");

        Indicador(String titulo) {
            numero.setFont(Tema.FONTE_NUMERO);
            numero.setForeground(Tema.NUMERO);
            detalhe.setFont(Tema.FONTE_PEQUENA);
            card.add(Tema.criarTextoSecundario(titulo), BorderLayout.NORTH);
            card.add(numero, BorderLayout.CENTER);
            card.add(detalhe, BorderLayout.SOUTH);
        }

        void mostrar(int valor, String texto, Color corDetalhe) {
            numero.setText(Integer.toString(valor));
            detalhe.setText(texto);
            detalhe.setForeground(corDetalhe);
        }
    }
}
