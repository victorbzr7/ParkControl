package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.model.Dono;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GerenciadorTransacaoJdbcTest extends BancoTesteBase {

    private final DonoDaoJdbc donoDao = new DonoDaoJdbc();

    @Test
    void commitPersisteAsAlteracoes() {
        GerenciadorTransacaoJdbc tx = new GerenciadorTransacaoJdbc(fabrica);
        Dono d = tx.emTransacao(c -> donoDao.inserir(c, novoDono()));
        assertTrue(donoDao.buscarPorId(conexao, d.getId()).isPresent());
    }

    @Test
    void excecaoDesfazTudoQueFoiFeitoNaTransacao() {
        GerenciadorTransacaoJdbc tx = new GerenciadorTransacaoJdbc(fabrica);
        Dono primeiro = novoDono();
        Dono repetido = novoDono();
        repetido.setCpf(primeiro.getCpf());

        assertThrows(ViolacaoIntegridadeException.class, () -> tx.emTransacao(c -> {
            donoDao.inserir(c, primeiro);   // inserido...
            return donoDao.inserir(c, repetido); // ...mas este falha (CPF duplicado)
        }));
        assertEquals(0, donoDao.listarTodos(conexao).size(), "o primeiro insert deve ter sido desfeito");
    }

    @Test
    void semTransacaoUsaAutoCommit() {
        GerenciadorTransacaoJdbc tx = new GerenciadorTransacaoJdbc(fabrica);
        tx.semTransacao(c -> donoDao.inserir(c, novoDono()));
        assertEquals(1, donoDao.listarTodos(conexao).size());
    }
}
