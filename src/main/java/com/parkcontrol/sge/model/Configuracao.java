package com.parkcontrol.sge.model;

import java.math.BigDecimal;

/**
 * Configuração do estacionamento: capacidade e tarifas (linha única da tabela
 * {@code configuracao}). Não consta na especificação; pedido do time.
 */
public class Configuracao {

    private int capacidade;
    private BigDecimal tarifaPrimeiraHora;
    private BigDecimal tarifaHoraAdicional;

    public Configuracao() {
    }

    public Configuracao(int capacidade, BigDecimal tarifaPrimeiraHora, BigDecimal tarifaHoraAdicional) {
        this.capacidade = capacidade;
        this.tarifaPrimeiraHora = tarifaPrimeiraHora;
        this.tarifaHoraAdicional = tarifaHoraAdicional;
    }

    public int getCapacidade() { return capacidade; }
    public void setCapacidade(int capacidade) { this.capacidade = capacidade; }
    public BigDecimal getTarifaPrimeiraHora() { return tarifaPrimeiraHora; }
    public void setTarifaPrimeiraHora(BigDecimal tarifaPrimeiraHora) { this.tarifaPrimeiraHora = tarifaPrimeiraHora; }
    public BigDecimal getTarifaHoraAdicional() { return tarifaHoraAdicional; }
    public void setTarifaHoraAdicional(BigDecimal tarifaHoraAdicional) { this.tarifaHoraAdicional = tarifaHoraAdicional; }
}
