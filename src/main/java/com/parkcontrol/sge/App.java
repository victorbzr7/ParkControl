package com.parkcontrol.sge;

import com.parkcontrol.sge.dao.GerenciadorTransacao;
import com.parkcontrol.sge.dao.jdbc.AdministradorDaoJdbc;
import com.parkcontrol.sge.dao.jdbc.ConfiguracaoBanco;
import com.parkcontrol.sge.dao.jdbc.ConfiguracaoDaoJdbc;
import com.parkcontrol.sge.dao.jdbc.EstadiaDaoJdbc;
import com.parkcontrol.sge.dao.jdbc.FabricaConexao;
import com.parkcontrol.sge.dao.jdbc.GerenciadorTransacaoJdbc;
import com.parkcontrol.sge.dao.jdbc.VeiculoDaoJdbc;
import com.parkcontrol.sge.service.AutenticacaoService;
import com.parkcontrol.sge.service.MovimentacaoService;
import com.parkcontrol.sge.service.Sessao;
import com.parkcontrol.sge.view.ContextoAplicacao;
import com.parkcontrol.sge.view.ExecutorUi;
import com.parkcontrol.sge.view.TelaPrincipal;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Ponto de entrada da aplicação desktop (Swing). Monta as camadas
 * DAO → Service → View (seção 10 da especificação) e pede o login.
 */
public final class App {

    private static final Logger LOG = Logger.getLogger(App.class.getName());

    private App() {
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> LOG.log(Level.SEVERE, "Erro não tratado em " + t.getName(), e));
        SwingUtilities.invokeLater(App::iniciar);
    }

    private static void iniciar() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            LOG.log(Level.FINE, "Look and feel do sistema indisponível; usando o padrão", e);
        }

        ContextoAplicacao contexto;
        try {
            contexto = montarContexto(ConfiguracaoBanco.daAplicacao());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Falha ao iniciar", e);
            JOptionPane.showMessageDialog(null, ExecutorUi.mensagem(e), "ParkControl - erro ao iniciar",
                    JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }

        TelaPrincipal principal = new TelaPrincipal(contexto);
        if (!principal.autenticar()) {
            System.exit(0);
            return;
        }
        principal.setVisible(true);
        principal.abrirMovimentacao();
    }

    /** Liga as implementações JDBC aos services. Público para reuso em testes e ferramentas. */
    public static ContextoAplicacao montarContexto(ConfiguracaoBanco configuracao) {
        GerenciadorTransacao transacao = new GerenciadorTransacaoJdbc(new FabricaConexao(configuracao));
        Sessao sessao = new Sessao();
        AutenticacaoService autenticacao = new AutenticacaoService(transacao, new AdministradorDaoJdbc(), sessao);
        MovimentacaoService movimentacao = new MovimentacaoService(transacao, new VeiculoDaoJdbc(),
                new EstadiaDaoJdbc(), new ConfiguracaoDaoJdbc(), sessao);
        return new ContextoAplicacao(transacao, sessao, autenticacao, movimentacao);
    }
}
