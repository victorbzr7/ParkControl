package com.parkcontrol.sge;

import com.parkcontrol.sge.dao.GerenciadorTransacao;
import com.parkcontrol.sge.dao.jdbc.AdministradorDaoJdbc;
import com.parkcontrol.sge.dao.jdbc.ConfiguracaoBanco;
import com.parkcontrol.sge.dao.jdbc.ConfiguracaoDaoJdbc;
import com.parkcontrol.sge.dao.jdbc.EstadiaDaoJdbc;
import com.parkcontrol.sge.dao.jdbc.FabricaConexao;
import com.parkcontrol.sge.dao.jdbc.GerenciadorTransacaoJdbc;
import com.parkcontrol.sge.dao.jdbc.VeiculoDaoJdbc;
import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.service.AdministradorService;
import com.parkcontrol.sge.service.AutenticacaoService;
import com.parkcontrol.sge.service.MovimentacaoService;
import com.parkcontrol.sge.service.Sessao;
import com.parkcontrol.sge.view.ContextoAplicacao;
import com.parkcontrol.sge.view.TelaPrincipal;
import com.parkcontrol.sge.view.Tema;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.logging.Logger;

/**
 * Ponto de entrada da aplicação desktop (Swing). Monta as camadas
 * DAO → Service → View (seção 10 da especificação) e pede o login.
 *
 * <p>Cada etapa da inicialização é anunciada no terminal; qualquer falha é
 * mostrada no terminal, em {@code logs/parkcontrol.log} e em um diálogo, e o
 * programa termina com código 1 (ver {@link Diagnostico}).</p>
 */
public final class App {

    private static final Logger LOG = Logger.getLogger(App.class.getName());

    private App() {
    }

    public static void main(String[] args) {
        Diagnostico.configurarLog();
        Diagnostico.info("Iniciando ParkControl SGE (Java " + System.getProperty("java.version") + ")");
        Diagnostico.info("Diretório de trabalho: " + Path.of("").toAbsolutePath());
        if (Diagnostico.getArquivoLog() != null) {
            Diagnostico.info("Log: " + Diagnostico.getArquivoLog());
        }
        if (GraphicsEnvironment.isHeadless()) {
            LOG.severe("Sem ambiente gráfico (java.awt.headless=true ou sessão sem tela). "
                    + "Rode em uma sessão do Windows com área de trabalho e sem -Djava.awt.headless=true.");
            System.exit(Diagnostico.SAIDA_SEM_INTERFACE);
        }
        Tema.aplicar(); // aparência (FlatLaf + paleta do ParkControl): único ponto onde o tema é definido
        Thread.setDefaultUncaughtExceptionHandler(Diagnostico::erroNaoTratado);
        try {
            SwingUtilities.invokeAndWait(App::iniciar);
        } catch (InvocationTargetException e) {
            Diagnostico.falhaFatal("iniciar a interface", e.getCause() != null ? e.getCause() : e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Diagnostico.falhaFatal("iniciar a interface", e);
        }
    }

    /** Roda na thread da interface. Nenhuma exceção escapa daqui sem ser mostrada. */
    private static void iniciar() {
        String etapa = "ler a configuração do banco";
        try {
            ConfiguracaoBanco configuracao = ConfiguracaoBanco.daAplicacao();
            Diagnostico.info("Banco: " + configuracao.getUrl() + " (usuário " + configuracao.getUsuario()
                    + "; " + configuracao.getOrigem() + ")");

            etapa = "conectar ao banco de dados";
            testarConexao(configuracao);
            Diagnostico.info("Conexão com o banco OK.");

            etapa = "montar os serviços";
            ContextoAplicacao contexto = montarContexto(configuracao);

            etapa = "criar a janela principal";
            TelaPrincipal principal = new TelaPrincipal(contexto);

            etapa = "exibir a tela de login";
            Diagnostico.info("Aguardando login...");
            if (!principal.autenticar()) {
                Diagnostico.info("Login cancelado pelo usuário. Encerrando (código 0).");
                System.exit(0);
                return;
            }

            etapa = "abrir a janela principal";
            principal.setVisible(true);
            principal.abrirMovimentacao();
            Administrador admin = contexto.getSessao().exigirAdministrador();
            Diagnostico.info("Janela principal aberta. Administrador: " + admin.getLogin() + ".");
        } catch (Throwable t) {
            Diagnostico.falhaFatal(etapa, t);
        }
    }

    /** Falha cedo, com mensagem clara, se o MySQL estiver parado ou as credenciais estiverem erradas. */
    private static void testarConexao(ConfiguracaoBanco configuracao) throws Exception {
        try (Connection c = new FabricaConexao(configuracao).abrir()) {
            if (!c.isValid(5)) {
                throw new IllegalStateException("O banco não respondeu.");
            }
        }
    }

    /** Liga as implementações JDBC aos services. Público para reuso em testes e ferramentas. */
    public static ContextoAplicacao montarContexto(ConfiguracaoBanco configuracao) {
        GerenciadorTransacao transacao = new GerenciadorTransacaoJdbc(new FabricaConexao(configuracao));
        Sessao sessao = new Sessao();
        AutenticacaoService autenticacao = new AutenticacaoService(transacao, new AdministradorDaoJdbc(), sessao);
        MovimentacaoService movimentacao = new MovimentacaoService(
                transacao,
                new VeiculoDaoJdbc(),
                new EstadiaDaoJdbc(),
                new ConfiguracaoDaoJdbc(),
                sessao
        );

        AdministradorService administrador = new AdministradorService(
                transacao,
                new AdministradorDaoJdbc(),
                sessao
        );

        return new ContextoAplicacao(
                transacao,
                sessao,
                autenticacao,
                movimentacao,
                administrador
        );
    }
}
