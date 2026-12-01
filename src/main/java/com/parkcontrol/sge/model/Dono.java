package com.parkcontrol.sge.model;

/** Dono de veículo (RF05-RF08). Um dono pode ter vários veículos (seção 6). */
public class Dono {

    private Long id;
    private String nome;
    private String cpf;
    private String telefone;
    private String email;

    public Dono() {
    }

    public Dono(Long id, String nome, String cpf, String telefone, String email) {
        this.id = id;
        this.nome = nome;
        this.cpf = cpf;
        this.telefone = telefone;
        this.email = email;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getCpf() { return cpf; }
    public void setCpf(String cpf) { this.cpf = cpf; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    @Override
    public String toString() {
        return nome;
    }
}
