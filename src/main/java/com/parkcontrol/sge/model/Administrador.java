package com.parkcontrol.sge.model;

/** Administrador do estacionamento (RF01-RF04). A senha é guardada apenas como hash (RNF06). */
public class Administrador {

    private Long id;
    private String nome;
    private String cpf;
    private String email;
    private String login;
    private String senhaHash;

    public Administrador() {
    }

    public Administrador(Long id, String nome, String cpf, String email, String login, String senhaHash) {
        this.id = id;
        this.nome = nome;
        this.cpf = cpf;
        this.email = email;
        this.login = login;
        this.senhaHash = senhaHash;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getCpf() { return cpf; }
    public void setCpf(String cpf) { this.cpf = cpf; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }
    public String getSenhaHash() { return senhaHash; }
    public void setSenhaHash(String senhaHash) { this.senhaHash = senhaHash; }

    @Override
    public String toString() {
        return nome + " (" + login + ")";
    }
}
