package com.parkcontrol.sge.service;

import com.parkcontrol.sge.dao.AdministradorDao;
import com.parkcontrol.sge.dao.GerenciadorTransacao;
import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.util.HashSenha;
import com.parkcontrol.sge.util.ValidadorCpf;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class AdministradorService {

    private static final Pattern FORMATO_EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final int MAX_NOME = 100;
    private static final int MAX_EMAIL = 150;
    private static final int MAX_LOGIN = 50;
    private static final int MIN_SENHA = 8;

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
            String nomeNormalizado = validarNome(nome);
            String cpfNormalizado = validarCpf(cpf);
            String emailNormalizado = validarEmail(email);
            String loginNormalizado = validarLogin(login);
            validarSenha(senha);

            try {
                return transacao.emTransacao(c -> {
                    if (administradorDao.buscarPorCpf(c, cpfNormalizado).isPresent()) {
                        throw new RegraNegocioException("Já existe um administrador com este CPF.");
                    }
                    if (administradorDao.buscarPorLogin(c, loginNormalizado).isPresent()) {
                        throw new RegraNegocioException("Este login já está em uso.");
                    }

                    Administrador administrador = new Administrador(
                            null, nomeNormalizado, cpfNormalizado, emailNormalizado,
                            loginNormalizado, HashSenha.gerar(senha));
                    administradorDao.inserir(c, administrador);
                    return administrador.getId();
                });
            } catch (ViolacaoIntegridadeException e) {
                throw converterDuplicidade(e);
            }
        } finally {
            HashSenha.limpar(senha);
        }
    }

    public List<Administrador> listarTodos() {
        sessao.exigirAdministrador();
        return transacao.semTransacao(c -> {
            List<Administrador> originais = administradorDao.listarTodos(c);
            List<Administrador> copias = new ArrayList<>(originais.size());
            for (Administrador admin : originais) {
                copias.add(new Administrador(admin.getId(), admin.getNome(), admin.getCpf(),
                        admin.getEmail(), admin.getLogin(), null));
            }
            return copias;
        });
    }

    public void editar(long id, String nome, String cpf, String email, String login) {
        Administrador autenticado = sessao.exigirAdministrador();
        if (!autenticado.getId().equals(id)) {
            throw new RegraNegocioException("Você só pode editar seus próprios dados.");
        }

        String nomeNormalizado = validarNome(nome);
        String cpfNormalizado = validarCpf(cpf);
        String emailNormalizado = validarEmail(email);
        String loginNormalizado = validarLogin(login);

        Administrador editado;
        try {
            editado = transacao.emTransacao(c -> {
                Administrador atual = administradorDao.buscarPorId(c, id)
                        .orElseThrow(() -> new RegraNegocioException("Administrador não encontrado."));

                administradorDao.buscarPorCpf(c, cpfNormalizado).ifPresent(outro -> {
                    if (!outro.getId().equals(id)) {
                        throw new RegraNegocioException("CPF já cadastrado.");
                    }
                });
                administradorDao.buscarPorLogin(c, loginNormalizado).ifPresent(outro -> {
                    if (!outro.getId().equals(id)) {
                        throw new RegraNegocioException("Login já cadastrado.");
                    }
                });

                atual.setNome(nomeNormalizado);
                atual.setCpf(cpfNormalizado);
                atual.setEmail(emailNormalizado);
                atual.setLogin(loginNormalizado);
                if (!administradorDao.atualizar(c, atual)) {
                    throw new RegraNegocioException("Não foi possível atualizar o administrador.");
                }
                return atual;
            });
        } catch (ViolacaoIntegridadeException e) {
            throw converterDuplicidade(e);
        }
        sessao.atualizar(editado); // só depois do commit
    }

    public void excluir(long id) {
        Administrador autenticado = sessao.exigirAdministrador();
        if (autenticado.getId().equals(id)) {
            throw new RegraNegocioException("Você não pode excluir sua própria conta.");
        }

        try {
            transacao.emTransacao(c -> {
                if (!administradorDao.excluir(c, id)) {
                    throw new RegraNegocioException("Administrador não encontrado.");
                }
                return null;
            });
        } catch (ViolacaoIntegridadeException e) {
            if (e.getTipo() == ViolacaoIntegridadeException.Tipo.REGISTRO_EM_USO) {
                throw new RegraNegocioException(
                        "Não é possível excluir este administrador, pois existem registros vinculados a ele.");
            }
            throw e;
        }
    }

    private static String validarNome(String nome) {
        String valor = textoObrigatorio(nome);
        if (valor.length() > MAX_NOME) {
            throw new RegraNegocioException("O nome deve ter no máximo 100 caracteres.");
        }
        return valor;
    }

    private static String validarCpf(String cpf) {
        String valor = textoObrigatorio(cpf);
        if (!ValidadorCpf.isValido(valor)) {
            throw new RegraNegocioException("Informe um CPF válido.");
        }
        return ValidadorCpf.normalizar(valor);
    }

    private static String validarEmail(String email) {
        String valor = textoObrigatorio(email);
        if (valor.length() > MAX_EMAIL) {
            throw new RegraNegocioException("O e-mail deve ter no máximo 150 caracteres.");
        }
        if (!FORMATO_EMAIL.matcher(valor).matches()) {
            throw new RegraNegocioException("Informe um e-mail válido no formato texto@texto.texto.");
        }
        return valor;
    }

    private static String validarLogin(String login) {
        String valor = textoObrigatorio(login);
        if (valor.length() > MAX_LOGIN) {
            throw new RegraNegocioException("O login deve ter no máximo 50 caracteres.");
        }
        return valor;
    }

    private static String textoObrigatorio(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new RegraNegocioException("Preencha todos os campos.");
        }
        return valor.trim();
    }

    private static void validarSenha(char[] senha) {
        if (senha == null || senha.length == 0) {
            throw new RegraNegocioException("Preencha todos os campos.");
        }
        if (senha.length < MIN_SENHA) {
            throw new RegraNegocioException("A senha deve ter no mínimo 8 caracteres.");
        }
    }

    private static RegraNegocioException converterDuplicidade(ViolacaoIntegridadeException e) {
        if (e.getTipo() != ViolacaoIntegridadeException.Tipo.DUPLICADO) {
            throw e;
        }
        if (e.isRestricao("uk_administrador_cpf")) {
            return new RegraNegocioException("Já existe um administrador com este CPF.", e);
        }
        if (e.isRestricao("uk_administrador_email")) {
            return new RegraNegocioException("Este e-mail já está em uso.", e);
        }
        if (e.isRestricao("uk_administrador_login")) {
            return new RegraNegocioException("Este login já está em uso.", e);
        }
        return new RegraNegocioException("Já existe um administrador com um dos dados informados.", e);
    }
}
