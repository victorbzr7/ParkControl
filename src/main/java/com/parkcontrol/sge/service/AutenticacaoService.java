package com.parkcontrol.sge.service;

import com.parkcontrol.sge.dao.AdministradorDao;
import com.parkcontrol.sge.dao.GerenciadorTransacao;
import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.util.HashSenha;

import java.util.Optional;

/** Autenticação de administradores (RNF05) com senha em PBKDF2 (RNF06). */
public class AutenticacaoService {

    static final String MENSAGEM_FALHA = "Login ou senha inválidos.";

    /**
     * Hash usado quando o login não existe, para que a resposta demore o mesmo
     * tempo e não revele quais logins estão cadastrados.
     */
    private static final String HASH_FICTICIO = HashSenha.gerar("senha-ficticia".toCharArray());

    private final GerenciadorTransacao transacao;
    private final AdministradorDao administradorDao;
    private final Sessao sessao;

    public AutenticacaoService(GerenciadorTransacao transacao, AdministradorDao administradorDao, Sessao sessao) {
        this.transacao = transacao;
        this.administradorDao = administradorDao;
        this.sessao = sessao;
    }

    /**
     * Autentica e inicia a sessão. O array {@code senha} é apagado ao final.
     *
     * @return o administrador logado (sem o hash da senha)
     * @throws RegraNegocioException se login ou senha estiverem incorretos
     */
    public Administrador entrar(String login, char[] senha) {
        try {
            if (login == null || login.isBlank() || senha == null || senha.length == 0) {
                throw new RegraNegocioException("Informe login e senha.");
            }
            Optional<Administrador> encontrado =
                    transacao.semTransacao(c -> administradorDao.buscarPorLogin(c, login.trim()));
            String hash = encontrado.map(Administrador::getSenhaHash).orElse(HASH_FICTICIO);
            boolean senhaConfere = HashSenha.verificar(senha, hash);
            if (encontrado.isEmpty() || !senhaConfere) {
                throw new RegraNegocioException(MENSAGEM_FALHA);
            }
            sessao.iniciar(encontrado.get());
            return sessao.exigirAdministrador();
        } finally {
            HashSenha.limpar(senha);
        }
    }

    public void sair() {
        sessao.encerrar();
    }
}
