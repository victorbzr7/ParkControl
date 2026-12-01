package com.parkcontrol.sge.service;

import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.util.HashSenha;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutenticacaoServiceTest {

    private Fakes.AdministradorDaoFake dao;
    private Sessao sessao;
    private AutenticacaoService service;

    @BeforeEach
    void preparar() {
        dao = new Fakes.AdministradorDaoFake();
        dao.inserir(null, new Administrador(null, "Maria Admin", "52998224725", "maria@example.com", "maria",
                HashSenha.gerar("segredo1".toCharArray())));
        sessao = new Sessao();
        service = new AutenticacaoService(new Fakes.TransacaoFake(), dao, sessao);
    }

    @Test
    void loginCorretoIniciaSessaoSemOHashDaSenha() {
        Administrador logado = service.entrar("maria", "segredo1".toCharArray());

        assertEquals("Maria Admin", logado.getNome());
        assertTrue(sessao.isAutenticado());
        assertEquals(logado.getId(), sessao.exigirAdministrador().getId());
        assertNull(sessao.exigirAdministrador().getSenhaHash(), "a sessão não deve guardar o hash");
    }

    @Test
    void loginComEspacosNasPontas() {
        service.entrar("  maria ", "segredo1".toCharArray());
        assertTrue(sessao.isAutenticado());
    }

    @Test
    void senhaErradaELoginInexistenteDaoAMesmaMensagem() {
        RegraNegocioException senhaErrada = assertThrows(RegraNegocioException.class,
                () -> service.entrar("maria", "errada".toCharArray()));
        RegraNegocioException loginInexistente = assertThrows(RegraNegocioException.class,
                () -> service.entrar("joao", "segredo1".toCharArray()));

        assertEquals(AutenticacaoService.MENSAGEM_FALHA, senhaErrada.getMessage());
        assertEquals(senhaErrada.getMessage(), loginInexistente.getMessage(), "não revelar quais logins existem");
        assertFalse(sessao.isAutenticado());
    }

    @Test
    void camposVazios() {
        assertThrows(RegraNegocioException.class, () -> service.entrar("", "x".toCharArray()));
        assertThrows(RegraNegocioException.class, () -> service.entrar("maria", new char[0]));
        assertThrows(RegraNegocioException.class, () -> service.entrar(null, null));
    }

    @Test
    void arrayDaSenhaEhApagadoAposOUso() {
        char[] certa = "segredo1".toCharArray();
        service.entrar("maria", certa);
        assertArrayEquals(new char[8], certa);

        char[] errada = "errada".toCharArray();
        assertThrows(RegraNegocioException.class, () -> service.entrar("maria", errada));
        assertArrayEquals(new char[6], errada);
    }

    @Test
    void sairEncerraSessao() {
        service.entrar("maria", "segredo1".toCharArray());
        service.sair();
        assertFalse(sessao.isAutenticado());
        assertThrows(RegraNegocioException.class, sessao::exigirAdministrador);
    }
}
