package com.parkcontrol.sge.model;

/**
 * Veículo (RF09-RF12). RN01: todo veículo pertence a exatamente um {@link Dono}.
 * A placa é guardada normalizada, sem hífen (AAA9999 ou AAA9A99).
 */
public class Veiculo {

    private Long id;
    private String placa;
    private String modelo;
    private String marca;
    private String cor;
    private Dono dono;

    public Veiculo() {
    }

    public Veiculo(Long id, String placa, String modelo, String marca, String cor, Dono dono) {
        this.id = id;
        this.placa = placa;
        this.modelo = modelo;
        this.marca = marca;
        this.cor = cor;
        this.dono = dono;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPlaca() { return placa; }
    public void setPlaca(String placa) { this.placa = placa; }
    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getCor() { return cor; }
    public void setCor(String cor) { this.cor = cor; }
    public Dono getDono() { return dono; }
    public void setDono(Dono dono) { this.dono = dono; }

    @Override
    public String toString() {
        return placa + " - " + marca + " " + modelo;
    }
}
