package com.parkcontrol.sge.service;

import com.parkcontrol.sge.model.Administrador;

import java.util.Optional;

/**
 * Administrador autenticado na aplicação (RNF05). Uma instância por execução do
 * programa, compartilhada pelos services e pelas telas.
 *
 * <p>Guarda uma cópia do administrador <b>sem</b> o hash da senha.</p>
 */
public class Sessao {

    private Administrador administrador;

    /** Inicia a sessão (chamado pelo {@link AutenticacaoService}). */
    synchronized void iniciar(Administrador autenticado) {
        this.administrador = new Administrador(autenticado.getId(), autenticado.getNome(), autenticado.getCpf(),
                autenticado.getEmail(), autenticado.getLogin(), null);
    }

    /**
     * Atualiza os dados do administrador logado depois que ele edita o próprio cadastro.
     * Não faz nada se a sessão foi encerrada ou trocada enquanto os dados eram gravados.
     */
    synchronized void atualizar(Administrador editado) {
        if (administrador != null && administrador.getId().equals(editado.getId())) {
            iniciar(editado);
        }
    }

    public synchronized void encerrar() {
        administrador = null;
    }

    public synchronized boolean isAutenticado() {
        return administrador != null;
    }

    public synchronized Optional<Administrador> getAdministrador() {
        return Optional.ofNullable(administrador);
    }

    /**
     * Garante que há um administrador logado (RN05: apenas administradores
     * registram entradas e saídas).
     *
     * @throws RegraNegocioException se ninguém estiver logado
     */
    public synchronized Administrador exigirAdministrador() {
        if (administrador == null) {
            throw new RegraNegocioException("Faça login como administrador para continuar.");
        }
        return administrador;
    }
}
