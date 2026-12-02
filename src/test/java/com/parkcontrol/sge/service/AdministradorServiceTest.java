
package com.parkcontrol.sge.service;

import com.parkcontrol.sge.model.Administrador;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdministradorServiceTest {

    private Fakes.TransacaoFake transacao;
    private Fakes.AdministradorDaoFake administradorDao;
    private Sessao sessao;
    private AdministradorService service;
    private Administrador admin;

    @BeforeEach
    void preparar() {
        transacao = new Fakes.TransacaoFake();
        administradorDao = new Fakes.AdministradorDaoFake();
        sessao = new Sessao();

        admin = administradorDao.inserir(null,
                new Administrador(null, "Ryan Teles", "12345678900",
                        "ryan@email.com", "ryan", "hash-antigo"));

        sessao.iniciar(admin);

        service = new AdministradorService(
                transacao, administradorDao, sessao);
    }

    @Test
    void cadastraAdministradorComSenhaHash() {
        char[] senha = "Senha123".toCharArray();

        long id = service.cadastrar(
                "Ana Silva", "98765432100",
                "ana@email.com", "ana", senha);

        Administrador cadastrado = administradorDao.dados.get(id);

        assertNotNull(cadastrado);
        assertEquals("Ana Silva", cadastrado.getNome());
        assertNotEquals("Senha123", cadastrado.getSenhaHash());
        assertTrue(transacao.transacoes > 0);
    }

    @Test
    void naoPermiteCadastrarCpfDuplicado() {
        RegraNegocioException ex = assertThrows(
                RegraNegocioException.class,
                () -> service.cadastrar(
                        "Outro Admin", "12345678900",
                        "outro@email.com", "outro",
                        "Senha123".toCharArray()));

        assertTrue(ex.getMessage().contains("CPF"));
    }

    @Test
    void naoPermiteCadastrarLoginDuplicado() {
        RegraNegocioException ex = assertThrows(
                RegraNegocioException.class,
                () -> service.cadastrar(
                        "Outro Admin", "98765432100",
                        "outro@email.com", "ryan",
                        "Senha123".toCharArray()));

        assertTrue(ex.getMessage().contains("login"));
    }

    @Test
    void listaAdministradoresSemExporHashDaSenha() {
        administradorDao.inserir(null,
                new Administrador(null, "Ana", "98765432100",
                        "ana@email.com", "ana", "hash-secreto"));

        var administradores = service.listarTodos();

        assertEquals(2, administradores.size());

        administradores.forEach(a ->
                assertNull(a.getSenhaHash()));
    }

    @Test
    void editaOsPropriosDados() {
        service.editar(admin.getId(),
                "Ryan Atualizado", "12345678900",
                "novo@email.com", "ryan");

        Administrador atualizado =
                administradorDao.dados.get(admin.getId());

        assertEquals("Ryan Atualizado", atualizado.getNome());
        assertEquals("novo@email.com", atualizado.getEmail());
    }

    @Test
    void naoPermiteEditarOutroAdministrador() {
        RegraNegocioException ex = assertThrows(
                RegraNegocioException.class,
                () -> service.editar(999L,
                        "Outro", "98765432100",
                        "outro@email.com", "outro"));

        assertTrue(ex.getMessage().contains("próprios dados"));
    }

    @Test
    void naoPermiteExcluirPropriaConta() {
        RegraNegocioException ex = assertThrows(
                RegraNegocioException.class,
                () -> service.excluir(admin.getId()));

        assertTrue(ex.getMessage().contains("própria conta"));
        assertTrue(administradorDao.dados.containsKey(admin.getId()));
    }

    @Test
    void permiteExcluirOutroAdministrador() {
        Administrador outro = administradorDao.inserir(null,
                new Administrador(null, "Ana", "98765432100",
                        "ana@email.com", "ana", "hash"));

        service.excluir(outro.getId());

        assertFalse(administradorDao.dados.containsKey(outro.getId()));
    }
}
