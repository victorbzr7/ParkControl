package com.parkcontrol.sge.view;

import com.parkcontrol.sge.dao.PersistenciaException;
import com.parkcontrol.sge.model.Configuracao;
import com.parkcontrol.sge.model.Dono;
import com.parkcontrol.sge.model.Estadia;
import com.parkcontrol.sge.model.Veiculo;
import com.parkcontrol.sge.service.RegraNegocioException;
import org.junit.jupiter.api.Test;

import javax.swing.JTextField;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Partes da interface testáveis sem abrir janelas. */
class ViewTest {

    private static final LocalDateTime ENTRADA = LocalDateTime.of(2026, 12, 1, 8, 0, 0);

    @Test
    void tabelaMostraPermanenciaEValorParcial() {
        Veiculo v = new Veiculo(1L, "TST1A11", "Onix", "Chevrolet", "Prata",
                new Dono(1L, "Ana Exemplo", "52998224725", null, null));
        Estadia e = new Estadia();
        e.setId(10L);
        e.setTicket("ABCDEF0123456789AB");
        e.setVeiculo(v);
        e.setEntrada(ENTRADA);

        EstadiasTableModel modelo = new EstadiasTableModel();
        modelo.atualizar(List.of(e), new Configuracao(100, new BigDecimal("10.00"), new BigDecimal("5.00")),
                ENTRADA.plusMinutes(125));

        assertEquals(1, modelo.getRowCount());
        assertEquals(EstadiasTableModel.COLUNAS.length, modelo.getColumnCount());
        assertEquals("ABCDEF0123456789AB", modelo.getValueAt(0, 0));
        assertEquals("TST1A11", modelo.getValueAt(0, 1));
        assertEquals("Chevrolet Onix", modelo.getValueAt(0, 2));
        assertEquals("Prata", modelo.getValueAt(0, 3));
        assertEquals("Ana Exemplo", modelo.getValueAt(0, 4));
        assertEquals("01/12/2026 08:00:00", modelo.getValueAt(0, 5));
        assertEquals("2 h 05 min", modelo.getValueAt(0, 6));
        assertEquals("R$ 20,00", modelo.getValueAt(0, 7));
        assertEquals(10L, modelo.getEstadia(0).getId());
    }

    @Test
    void tabelaNaoCalculaComRelogioAntesDaEntrada() {
        Estadia e = new Estadia();
        e.setVeiculo(new Veiculo(1L, "TST1A11", "Onix", "Chevrolet", "Prata", null));
        e.setEntrada(ENTRADA);
        EstadiasTableModel modelo = new EstadiasTableModel();
        modelo.atualizar(List.of(e), new Configuracao(1, BigDecimal.TEN, BigDecimal.ONE), ENTRADA.minusMinutes(1));
        assertEquals("", modelo.getValueAt(0, 6));
        assertEquals("", modelo.getValueAt(0, 7));
        assertEquals("", modelo.getValueAt(0, 4));
    }

    @Test
    void filtroDePlacaConverteELimita() {
        assertEquals("ABC-1D23", FiltroPlaca.limpar("abc-1d23"));
        assertEquals("ABC1234", FiltroPlaca.limpar(" a.b c/1234 "));
        assertEquals("", FiltroPlaca.limpar(null));

        JTextField campo = new JTextField();
        FiltroPlaca.aplicar(campo);
        campo.setText("abc-1234xyz");
        assertEquals("ABC-1234", campo.getText());
        campo.setText("tst1a11");
        assertEquals("TST1A11", campo.getText());
    }

    @Test
    void formatos() {
        assertEquals("R$ 1.234,50", Formatos.moeda(new BigDecimal("1234.5")));
        assertEquals("", Formatos.moeda(null));
        assertEquals("01/12/2026 08:00:00", Formatos.dataHora(ENTRADA));
        assertEquals("08:00:00", Formatos.hora(ENTRADA));
        assertEquals("", Formatos.dataHora(null));
    }

    @Test
    void mensagensDeErroParaOUsuario() {
        assertEquals("Veículo não cadastrado", ExecutorUi.mensagem(new RegraNegocioException("Veículo não cadastrado")));
        assertTrue(ExecutorUi.mensagem(new PersistenciaException("Não foi possível conectar ao banco de dados."))
                .startsWith("Não foi possível conectar"));
        assertTrue(ExecutorUi.mensagem(new IllegalStateException("detalhe interno")).startsWith("Ocorreu um erro inesperado"));
    }
}
