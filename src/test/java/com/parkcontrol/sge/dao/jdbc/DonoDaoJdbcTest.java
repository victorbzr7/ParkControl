package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.model.Dono;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DonoDaoJdbcTest extends BancoTesteBase {

    private final DonoDaoJdbc dao = new DonoDaoJdbc();

    @Test
    void crudCompleto() {
        Dono d = dao.inserir(conexao, novoDono());
        assertNotNull(d.getId());

        Dono lido = dao.buscarPorId(conexao, d.getId()).orElseThrow();
        assertEquals(d.getNome(), lido.getNome());
        assertEquals(d.getCpf(), lido.getCpf());
        assertEquals(d.getTelefone(), lido.getTelefone());
        assertEquals(d.getEmail(), lido.getEmail());
        assertEquals(d.getId(), dao.buscarPorCpf(conexao, d.getCpf()).orElseThrow().getId());

        d.setNome("Nome Alterado");
        d.setTelefone(null);
        d.setEmail("  ");
        assertTrue(dao.atualizar(conexao, d));
        lido = dao.buscarPorId(conexao, d.getId()).orElseThrow();
        assertEquals("Nome Alterado", lido.getNome());
        assertNull(lido.getTelefone());
        assertNull(lido.getEmail(), "texto em branco é gravado como NULL");

        assertEquals(1, dao.listarTodos(conexao).size());
        assertTrue(dao.excluir(conexao, d.getId()));
        assertTrue(dao.buscarPorId(conexao, d.getId()).isEmpty());
        assertFalse(dao.excluir(conexao, d.getId()));
    }

    @Test
    void atualizarIdInexistenteRetornaFalse() {
        Dono d = novoDono();
        d.setId(-1L);
        assertFalse(dao.atualizar(conexao, d));
    }

    @Test
    void cpfUnico() {
        Dono d = donoSalvo();
        Dono outro = novoDono();
        outro.setCpf(d.getCpf());
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.inserir(conexao, outro));
        assertTrue(ex.isRestricao("uk_dono_cpf"));
    }

    @Test
    void cpfComFormatoInvalidoRecusadoPeloBanco() {
        Dono d = novoDono();
        d.setCpf("123.456.789");
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.inserir(conexao, d));
        assertEquals(ViolacaoIntegridadeException.Tipo.CHECK, ex.getTipo());
        assertEquals("ck_dono_cpf", ex.getRestricao());
    }

    @Test
    void naoExcluiDonoComVeiculo() {
        Dono d = donoSalvo();
        new VeiculoDaoJdbc().inserir(conexao, novoVeiculo(d));
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.excluir(conexao, d.getId()));
        assertEquals(ViolacaoIntegridadeException.Tipo.REGISTRO_EM_USO, ex.getTipo());
        assertEquals("fk_veiculo_dono", ex.getRestricao());
    }
}
