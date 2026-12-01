package com.parkcontrol.sge.view;

import com.parkcontrol.sge.dao.PersistenciaException;
import com.parkcontrol.sge.service.RegraNegocioException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Window;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Executa operações de banco fora da thread da interface (a tela não congela) e
 * trata as exceções de forma uniforme (RNF09):
 * <ul>
 *   <li>{@link RegraNegocioException}: aviso com a mensagem da regra;</li>
 *   <li>{@link PersistenciaException}: erro de banco, registrado no log;</li>
 *   <li>qualquer outra: erro inesperado, registrado no log.</li>
 * </ul>
 */
public final class ExecutorUi {

    private static final Logger LOG = Logger.getLogger(ExecutorUi.class.getName());

    private ExecutorUi() {
    }

    /** Roda {@code tarefa} em segundo plano e entrega o resultado a {@code sucesso} na thread da interface. */
    public static <T> void executar(Component pai, Supplier<T> tarefa, Consumer<T> sucesso) {
        executar(pai, tarefa, sucesso, erro -> mostrarErro(pai, erro), null);
    }

    /**
     * Versão completa.
     *
     * @param erro   tratamento de erro (na thread da interface)
     * @param aoFinal executado sempre ao terminar, com ou sem erro (pode ser {@code null})
     */
    public static <T> void executar(Component pai, Supplier<T> tarefa, Consumer<T> sucesso,
                                    Consumer<Throwable> erro, Runnable aoFinal) {
        Window janela = pai == null ? null : SwingUtilities.getWindowAncestor(pai);
        if (janela != null) {
            janela.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return tarefa.get();
            }

            @Override
            protected void done() {
                try {
                    T resultado = get();
                    if (sucesso != null) {
                        sucesso.accept(resultado);
                    }
                } catch (ExecutionException e) {
                    erro.accept(e.getCause() != null ? e.getCause() : e);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (RuntimeException e) {
                    erro.accept(e); // falha no próprio tratamento de sucesso
                } finally {
                    if (janela != null) {
                        janela.setCursor(Cursor.getDefaultCursor());
                    }
                    if (aoFinal != null) {
                        aoFinal.run();
                    }
                }
            }
        }.execute();
    }

    /** Mensagem amigável para o usuário, conforme o tipo da exceção. */
    public static String mensagem(Throwable erro) {
        if (erro instanceof RegraNegocioException) {
            return erro.getMessage();
        }
        if (erro instanceof PersistenciaException) {
            return erro.getMessage() + "\nSe o problema continuar, verifique se o MySQL está em execução.";
        }
        return "Ocorreu um erro inesperado. Detalhes foram registrados no log.\n(" + erro.getClass().getSimpleName() + ")";
    }

    public static void mostrarErro(Component pai, Throwable erro) {
        if (erro instanceof RegraNegocioException) {
            JOptionPane.showMessageDialog(pai, erro.getMessage(), "Atenção", JOptionPane.WARNING_MESSAGE);
            return;
        }
        LOG.log(Level.SEVERE, "Falha em operação da interface", erro);
        String titulo = erro instanceof PersistenciaException ? "Erro no banco de dados" : "Erro inesperado";
        JOptionPane.showMessageDialog(pai, mensagem(erro), titulo, JOptionPane.ERROR_MESSAGE);
    }
}
