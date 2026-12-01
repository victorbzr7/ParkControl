package com.parkcontrol.sge.view;

import com.parkcontrol.sge.model.Configuracao;
import com.parkcontrol.sge.model.Estadia;
import com.parkcontrol.sge.model.Veiculo;
import com.parkcontrol.sge.service.CalculadoraTarifa;

import javax.swing.table.AbstractTableModel;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Lista de veículos estacionados (RF17), com permanência e valor parcial
 * calculados até o instante {@code agora}.
 */
public class EstadiasTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    static final String[] COLUNAS = {"Ticket", "Placa", "Veículo", "Cor", "Dono", "Entrada", "Permanência", "Valor parcial"};

    private transient List<Estadia> estadias = new ArrayList<>();
    private transient Configuracao configuracao;
    private transient LocalDateTime agora;

    public void atualizar(List<Estadia> novas, Configuracao configuracao, LocalDateTime agora) {
        this.estadias = new ArrayList<>(novas);
        this.configuracao = configuracao;
        this.agora = agora;
        fireTableDataChanged();
    }

    public Estadia getEstadia(int linha) {
        return estadias.get(linha);
    }

    @Override
    public int getRowCount() {
        return estadias.size();
    }

    @Override
    public int getColumnCount() {
        return COLUNAS.length;
    }

    @Override
    public String getColumnName(int coluna) {
        return COLUNAS[coluna];
    }

    @Override
    public Object getValueAt(int linha, int coluna) {
        Estadia e = estadias.get(linha);
        Veiculo v = e.getVeiculo();
        switch (coluna) {
            case 0: return e.getTicket();
            case 1: return v.getPlaca();
            case 2: return v.getMarca() + " " + v.getModelo();
            case 3: return v.getCor();
            case 4: return v.getDono() == null ? "" : v.getDono().getNome();
            case 5: return Formatos.dataHora(e.getEntrada());
            case 6: return podeCalcular(e) ? CalculadoraTarifa.formatarTempo(CalculadoraTarifa.minutos(e.getEntrada(), agora)) : "";
            case 7: return podeCalcular(e) ? Formatos.moeda(CalculadoraTarifa.valor(e.getEntrada(), agora, configuracao)) : "";
            default: throw new IndexOutOfBoundsException(coluna);
        }
    }

    private boolean podeCalcular(Estadia e) {
        return agora != null && configuracao != null && e.getEntrada() != null && !agora.isBefore(e.getEntrada());
    }
}
