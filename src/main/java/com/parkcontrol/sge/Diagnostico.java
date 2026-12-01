package com.parkcontrol.sge;

import com.parkcontrol.sge.view.ExecutorUi;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Log e tratamento de falhas da aplicação. Garante que nenhum erro de
 * inicialização termine o programa em silêncio: ele aparece no terminal, no
 * arquivo de log e em um diálogo na tela.
 *
 * <p>Códigos de saída: 0 = encerrado pelo usuário; 1 = erro ao iniciar ou erro
 * fatal; 2 = sem ambiente gráfico.</p>
 */
public final class Diagnostico {

    public static final int SAIDA_ERRO = 1;
    public static final int SAIDA_SEM_INTERFACE = 2;

    private static final Logger LOG = Logger.getLogger("com.parkcontrol.sge");
    private static final String PREFIXO = "[ParkControl] ";
    private static final AtomicBoolean ENCERRANDO = new AtomicBoolean();
    private static volatile Path arquivoLog;

    private Diagnostico() {
    }

    /**
     * Liga o log: arquivo {@code logs/parkcontrol.log} (tudo, com stack trace) e
     * terminal (avisos e erros, resumidos). Se o arquivo não puder ser criado,
     * segue só com o terminal e avisa.
     */
    public static void configurarLog() {
        Logger raiz = Logger.getLogger("");
        for (Handler h : raiz.getHandlers()) {
            raiz.removeHandler(h);
        }
        ConsoleHandler console = new ConsoleHandler(); // escreve em System.err
        console.setLevel(Level.WARNING);
        console.setFormatter(new FormatoTerminal());
        raiz.addHandler(console);
        raiz.setLevel(Level.INFO);

        Path caminho = Path.of("logs", "parkcontrol.log").toAbsolutePath();
        try {
            Files.createDirectories(caminho.getParent());
            System.setProperty("java.util.logging.SimpleFormatter.format",
                    "%1$tF %1$tT %4$-7s %3$s - %5$s%6$s%n");
            FileHandler arquivo = new FileHandler(caminho.toString(), 2_000_000, 1, true);
            arquivo.setEncoding("UTF-8");
            arquivo.setFormatter(new SimpleFormatter());
            arquivo.setLevel(Level.ALL);
            raiz.addHandler(arquivo);
            arquivoLog = caminho;
        } catch (IOException | RuntimeException e) {
            System.err.println(PREFIXO + "AVISO: não foi possível criar o arquivo de log " + caminho + ": " + e);
        }
    }

    public static Path getArquivoLog() {
        return arquivoLog;
    }

    /** Mensagem de andamento: terminal (stdout) e arquivo de log. */
    public static void info(String mensagem) {
        System.out.println(PREFIXO + mensagem);
        LOG.info(mensagem);
    }

    /**
     * Erro que impede o programa de continuar: registra (terminal + arquivo),
     * mostra um diálogo e encerra com código {@value #SAIDA_ERRO}.
     */
    public static void falhaFatal(String etapa, Throwable erro) {
        if (!ENCERRANDO.compareAndSet(false, true)) {
            return;
        }
        LOG.log(Level.SEVERE, "Falha ao " + etapa, erro);
        mostrarDialogo("Não foi possível " + etapa + ".\n\n" + descrever(erro) + rodapeLog(),
                "ParkControl - erro ao iniciar");
        System.exit(SAIDA_ERRO);
    }

    /**
     * Exceção que escapou de qualquer tratamento. Se ainda houver janela aberta,
     * avisa e deixa o programa seguir; se não houver, é fatal (senão a JVM
     * terminaria sem nenhuma mensagem).
     */
    public static void erroNaoTratado(Thread thread, Throwable erro) {
        if (!haJanelaVisivel()) {
            falhaFatal("continuar a execução (erro na thread " + thread.getName() + ")", erro);
            return;
        }
        LOG.log(Level.SEVERE, "Erro não tratado na thread " + thread.getName(), erro);
        mostrarDialogo("Ocorreu um erro inesperado.\n\n" + descrever(erro) + rodapeLog(), "ParkControl - erro");
    }

    /** Mensagem para o usuário: a mensagem amigável e, se útil, o tipo do erro. */
    static String descrever(Throwable erro) {
        String amigavel = ExecutorUi.mensagem(erro);
        Throwable raiz = erro;
        while (raiz.getCause() != null && raiz.getCause() != raiz) {
            raiz = raiz.getCause();
        }
        if (raiz != erro && raiz.getMessage() != null) {
            amigavel += "\n\nCausa: " + raiz.getMessage();
        }
        return amigavel;
    }

    private static String rodapeLog() {
        return arquivoLog == null ? "" : "\n\nDetalhes no log: " + arquivoLog;
    }

    private static boolean haJanelaVisivel() {
        return !GraphicsEnvironment.isHeadless()
                && Arrays.stream(Window.getWindows()).anyMatch(Window::isVisible);
    }

    private static void mostrarDialogo(String texto, String titulo) {
        if (GraphicsEnvironment.isHeadless()) {
            return; // a mensagem já foi para o terminal e o log
        }
        Runnable dialogo = () -> JOptionPane.showMessageDialog(null, texto, titulo, JOptionPane.ERROR_MESSAGE);
        try {
            if (SwingUtilities.isEventDispatchThread()) {
                dialogo.run();
            } else {
                SwingUtilities.invokeAndWait(dialogo);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable e) { // o diálogo não pode esconder o erro original
            System.err.println(PREFIXO + "Não foi possível exibir a janela de erro: " + e);
        }
    }

    /** Terminal: uma linha por erro, com a cadeia de causas, sem stack trace (que vai para o arquivo). */
    private static final class FormatoTerminal extends Formatter {
        private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

        @Override
        public String format(LogRecord r) {
            StringBuilder sb = new StringBuilder()
                    .append(PREFIXO).append(HORA.format(LocalDateTime.now())).append(' ')
                    .append(r.getLevel() == Level.SEVERE ? "ERRO" : "AVISO").append(": ")
                    .append(formatMessage(r)).append(System.lineSeparator());
            for (Throwable t = r.getThrown(); t != null; t = t.getCause() == t ? null : t.getCause()) {
                sb.append("    causa: ").append(t.getClass().getName());
                if (t.getMessage() != null) {
                    sb.append(": ").append(t.getMessage().replaceAll("\\R+", " "));
                }
                sb.append(System.lineSeparator());
            }
            if (r.getThrown() != null && arquivoLog != null) {
                sb.append("    detalhes: ").append(arquivoLog).append(System.lineSeparator());
            }
            return sb.toString();
        }
    }

    /** Formata um registro como aparece no terminal (usado nos testes). */
    static String formatarParaTerminal(LogRecord registro) {
        return new FormatoTerminal().format(registro);
    }
}
