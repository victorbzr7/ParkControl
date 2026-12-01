package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.model.Veiculo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdministradorDaoJdbcTest extends BancoTesteBase {

    private final AdministradorDaoJdbc dao = new AdministradorDaoJdbc();

    @Test
    void inserirEBuscarPorIdLoginECpf() {
        Administrador a = dao.inserir(conexao, novoAdministrador());
        assertNotNull(a.getId());

        Administrador lido = dao.buscarPorId(conexao, a.getId()).orElseThrow();
        assertEquals(a.getNome(), lido.getNome());
        assertEquals(a.getCpf(), lido.getCpf());
        assertEquals(a.getEmail(), lido.getEmail());
        assertEquals(a.getLogin(), lido.getLogin());
        assertEquals(a.getSenhaHash(), lido.getSenhaHash());

        assertEquals(a.getId(), dao.buscarPorLogin(conexao, a.getLogin()).orElseThrow().getId());
        assertEquals(a.getId(), dao.buscarPorCpf(conexao, a.getCpf()).orElseThrow().getId());
        assertTrue(dao.buscarPorLogin(conexao, "inexistente").isEmpty());
        assertTrue(dao.buscarPorId(conexao, -1).isEmpty());
    }

    @Test
    void atualizarNaoAlteraSenha() {
        Administrador a = administradorSalvo();
        a.setNome("Nome Novo");
        a.setLogin("login.novo");
        a.setSenhaHash("ignorado");
        assertTrue(dao.atualizar(conexao, a));

        Administrador lido = dao.buscarPorId(conexao, a.getId()).orElseThrow();
        assertEquals("Nome Novo", lido.getNome());
        assertEquals("login.novo", lido.getLogin());
        assertFalse("ignorado".equals(lido.getSenhaHash()));
    }

    @Test
    void atualizarSenha() {
        Administrador a = administradorSalvo();
        assertTrue(dao.atualizarSenha(conexao, a.getId(), "novo-hash"));
        assertEquals("novo-hash", dao.buscarPorId(conexao, a.getId()).orElseThrow().getSenhaHash());
        assertFalse(dao.atualizarSenha(conexao, -1, "x"));
    }

    @Test
    void listarOrdenadoPorNome() {
        Administrador b = novoAdministrador();
        b.setNome("Bruna");
        Administrador a = novoAdministrador();
        a.setNome("Alice");
        dao.inserir(conexao, b);
        dao.inserir(conexao, a);

        List<Administrador> lista = dao.listarTodos(conexao);
        assertEquals(List.of("Alice", "Bruna"), lista.stream().map(Administrador::getNome).toList());
    }

    @Test
    void excluir() {
        Administrador a = administradorSalvo();
        assertTrue(dao.excluir(conexao, a.getId()));
        assertTrue(dao.buscarPorId(conexao, a.getId()).isEmpty());
        assertFalse(dao.excluir(conexao, a.getId()));
    }

    @Test
    void loginCpfEEmailSaoUnicos() {
        Administrador a = administradorSalvo();

        Administrador mesmoLogin = novoAdministrador();
        mesmoLogin.setLogin(a.getLogin());
        assertRestricao("uk_administrador_login", () -> dao.inserir(conexao, mesmoLogin));

        Administrador mesmoCpf = novoAdministrador();
        mesmoCpf.setCpf(a.getCpf());
        assertRestricao("uk_administrador_cpf", () -> dao.inserir(conexao, mesmoCpf));

        Administrador mesmoEmail = novoAdministrador();
        mesmoEmail.setEmail(a.getEmail());
        assertRestricao("uk_administrador_email", () -> dao.inserir(conexao, mesmoEmail));
    }

    @Test
    void naoExcluiAdministradorQueRegistrouEstadia() {
        Administrador a = administradorSalvo();
        Veiculo v = veiculoSalvo();
        new EstadiaDaoJdbc().inserir(conexao, novaEntrada(v, a, LocalDateTime.of(2026, 12, 1, 8, 0)));

        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.excluir(conexao, a.getId()));
        assertEquals(ViolacaoIntegridadeException.Tipo.REGISTRO_EM_USO, ex.getTipo());
        assertEquals("fk_estadia_admin_entrada", ex.getRestricao());
    }

    private static void assertRestricao(String restricao, Runnable acao) {
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class, acao::run);
        assertEquals(ViolacaoIntegridadeException.Tipo.DUPLICADO, ex.getTipo());
        assertEquals(restricao, ex.getRestricao());
    }
}
