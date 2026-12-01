package com.parkcontrol.sge.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Estadia: período em que um veículo permanece no estacionamento (RF13-RF17).
 * Enquanto {@code saida} for nula, a estadia está ativa (veículo estacionado).
 */
public class Estadia {

    private Long id;
    private String ticket;
    private Veiculo veiculo;
    private LocalDateTime entrada;
    private LocalDateTime saida;
    private Integer tempoTotalMinutos;
    private BigDecimal valorCobrado;
    private Long adminEntradaId;
    private Long adminSaidaId;

    public Estadia() {
    }

    public boolean isAtiva() {
        return saida == null;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTicket() { return ticket; }
    public void setTicket(String ticket) { this.ticket = ticket; }
    public Veiculo getVeiculo() { return veiculo; }
    public void setVeiculo(Veiculo veiculo) { this.veiculo = veiculo; }
    public LocalDateTime getEntrada() { return entrada; }
    public void setEntrada(LocalDateTime entrada) { this.entrada = entrada; }
    public LocalDateTime getSaida() { return saida; }
    public void setSaida(LocalDateTime saida) { this.saida = saida; }
    public Integer getTempoTotalMinutos() { return tempoTotalMinutos; }
    public void setTempoTotalMinutos(Integer tempoTotalMinutos) { this.tempoTotalMinutos = tempoTotalMinutos; }
    public BigDecimal getValorCobrado() { return valorCobrado; }
    public void setValorCobrado(BigDecimal valorCobrado) { this.valorCobrado = valorCobrado; }
    public Long getAdminEntradaId() { return adminEntradaId; }
    public void setAdminEntradaId(Long adminEntradaId) { this.adminEntradaId = adminEntradaId; }
    public Long getAdminSaidaId() { return adminSaidaId; }
    public void setAdminSaidaId(Long adminSaidaId) { this.adminSaidaId = adminSaidaId; }

    @Override
    public String toString() {
        return "Estadia " + ticket + (veiculo != null ? " - " + veiculo.getPlaca() : "");
    }
}
