package com.parkcontrol.sge.service;

/** Situação atual do estacionamento. */
public final class Ocupacao {

    private final int capacidade;
    private final int ocupadas;

    public Ocupacao(int capacidade, int ocupadas) {
        this.capacidade = capacidade;
        this.ocupadas = ocupadas;
    }

    public int getCapacidade() { return capacidade; }
    public int getOcupadas() { return ocupadas; }
    public int getLivres() { return Math.max(0, capacidade - ocupadas); }
    public boolean isLotado() { return ocupadas >= capacidade; }
}
