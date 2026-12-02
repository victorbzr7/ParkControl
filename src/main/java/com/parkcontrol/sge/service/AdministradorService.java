
package com.parkcontrol.sge.service;

import com.parkcontrol.sge.dao.AdministradorDao;
import com.parkcontrol.sge.dao.GerenciadorTransacao;
import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.util.HashSenha;
import java.util.List;


public class AdministradorService {

    private final GerenciadorTransacao transacao;
    private final AdministradorDao administradorDao;
    private final Sessao sessao;

    public AdministradorService(
            GerenciadorTransacao transacao,
            AdministradorDao administradorDao,
            Sessao sessao) {

        this.transacao = transacao;
        this.administradorDao = administradorDao;
        this.sessao = sessao;
    }

    public long cadastrar(String nome, String cpf, String email, String login, char[] senha) {

    try {
        sessao.exigirAdministrador();

        if (nome == null || nome.isBlank()
                || cpf == null || cpf.isBlank()
                || email == null || email.isBlank()
                || login == null || login.isBlank()
                || senha == null || senha.length == 0) {
            throw new RegraNegocioException("Preencha todos os campos.");
        }

        return transacao.emTransacao(c -> {

            if (administradorDao.buscarPorCpf(c, cpf.trim()).isPresent()) {
                throw new RegraNegocioException("Já existe um administrador com este CPF.");
            }

            if (administradorDao.buscarPorLogin(c, login.trim()).isPresent()) {
                throw new RegraNegocioException("Este login já está em uso.");
            }

            String senhaHash = HashSenha.gerar(senha);

            Administrador administrador = new Administrador(
                    null,
                    nome.trim(),
                    cpf.trim(),
                    email.trim(),
                    login.trim(),
                    senhaHash
            );

            administradorDao.inserir(c, administrador);

            return administrador.getId();
        });

    } finally {
        HashSenha.limpar(senha);
    }
}
public List<Administrador> listarTodos() {
    sessao.exigirAdministrador();

    return transacao.semTransacao(c -> {
        List<Administrador> administradores = administradorDao.listarTodos(c);

        administradores.forEach(admin -> admin.setSenhaHash(null));

        return administradores;
    });
}

public void editar(long id, String nome, String cpf, String email, String login) {
    Administrador autenticado = sessao.exigirAdministrador();

    if (!autenticado.getId().equals(id)) {
        throw new RegraNegocioException("Você só pode editar seus próprios dados.");
    }

    if (nome == null || nome.isBlank()
            || cpf == null || cpf.isBlank()
            || email == null || email.isBlank()
            || login == null || login.isBlank()) {
        throw new RegraNegocioException("Preencha todos os campos.");
    }

    transacao.emTransacao(c -> {
        Administrador atual = administradorDao.buscarPorId(c, id)
                .orElseThrow(() -> new RegraNegocioException("Administrador não encontrado."));

        administradorDao.buscarPorCpf(c, cpf.trim()).ifPresent(outro -> {
            if (!outro.getId().equals(id)) {
                throw new RegraNegocioException("CPF já cadastrado.");
            }
        });

        administradorDao.buscarPorLogin(c, login.trim()).ifPresent(outro -> {
            if (!outro.getId().equals(id)) {
                throw new RegraNegocioException("Login já cadastrado.");
            }
        });

        atual.setNome(nome.trim());
        atual.setCpf(cpf.trim());
        atual.setEmail(email.trim());
        atual.setLogin(login.trim());

            if (!administradorDao.atualizar(c, atual)) {
                 throw new RegraNegocioException("Não foi possível atualizar o administrador.");
        }

        return null;
    });
}

public void excluir(long id) {
    Administrador autenticado = sessao.exigirAdministrador();

    if (autenticado.getId().equals(id)) {
        throw new RegraNegocioException("Você não pode excluir sua própria conta.");
    }

    try {
        transacao.emTransacao(c -> {
            boolean excluido = administradorDao.excluir(c, id);

            if (!excluido) {
                throw new RegraNegocioException("Administrador não encontrado.");
            }

            return null;
        });

    } catch (ViolacaoIntegridadeException e) {
        if (e.getTipo() == ViolacaoIntegridadeException.Tipo.REGISTRO_EM_USO) {
            throw new RegraNegocioException(
                    "Não é possível excluir este administrador, pois existem registros vinculados a ele."
            );
        }

        throw e;
    }
}

}
