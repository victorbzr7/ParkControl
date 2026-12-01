package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.model.Dono;
import com.parkcontrol.sge.model.Veiculo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VeiculoDaoJdbcTest extends BancoTesteBase {

    private final VeiculoDaoJdbc dao = new VeiculoDaoJdbc();

    @Test
    void crudCompletoComDonoPreenchido() {
        Dono dono = donoSalvo();
        Veiculo v = dao.inserir(conexao, novoVeiculo(dono));
        assertNotNull(v.getId());

        Veiculo lido = dao.buscarPorId(conexao, v.getId()).orElseThrow();
        assertEquals(v.getPlaca(), lido.getPlaca());
        assertEquals(v.getModelo(), lido.getModelo());
        assertEquals(v.getMarca(), lido.getMarca());
        assertEquals(v.getCor(), lido.getCor());
        assertEquals(dono.getId(), lido.getDono().getId());
        assertEquals(dono.getNome(), lido.getDono().getNome());

        Dono outroDono = donoSalvo();
        v.setCor("Azul");
        v.setDono(outroDono);
        assertTrue(dao.atualizar(conexao, v));
        lido = dao.buscarPorPlaca(conexao, v.getPlaca()).orElseThrow();
        assertEquals("Azul", lido.getCor());
        assertEquals(outroDono.getId(), lido.getDono().getId());

        assertTrue(dao.excluir(conexao, v.getId()));
        assertTrue(dao.buscarPorId(conexao, v.getId()).isEmpty());
        assertFalse(dao.excluir(conexao, v.getId()));
    }

    @Test
    void buscarPorPlacaInexistente() {
        assertTrue(dao.buscarPorPlaca(conexao, "ZZZ9Z99").isEmpty());
    }

    @Test
    void listarTodosEListarPorDono() {
        Dono ana = donoSalvo();
        Dono bia = donoSalvo();
        Veiculo v1 = dao.inserir(conexao, novoVeiculo(ana));
        Veiculo v2 = dao.inserir(conexao, novoVeiculo(ana));
        Veiculo v3 = dao.inserir(conexao, novoVeiculo(bia));

        assertEquals(List.of(v1.getPlaca(), v2.getPlaca(), v3.getPlaca()),
                dao.listarTodos(conexao).stream().map(Veiculo::getPlaca).toList());
        assertEquals(List.of(v1.getPlaca(), v2.getPlaca()),
                dao.listarPorDono(conexao, ana.getId()).stream().map(Veiculo::getPlaca).toList());
    }

    @Test
    void placaUnica() {
        Veiculo v = veiculoSalvo();
        Veiculo outro = novoVeiculo(donoSalvo());
        outro.setPlaca(v.getPlaca());
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.inserir(conexao, outro));
        assertEquals(ViolacaoIntegridadeException.Tipo.DUPLICADO, ex.getTipo());
        assertEquals("uk_veiculo_placa", ex.getRestricao());
    }

    @Test
    void placaForaDoFormatoRecusadaPeloBanco() {
        Veiculo v = novoVeiculo(donoSalvo());
        v.setPlaca("abc1234");
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.inserir(conexao, v));
        assertEquals("ck_veiculo_placa", ex.getRestricao());
    }

    @Test
    void rn01VeiculoExigeDonoExistente() {
        assertThrows(IllegalArgumentException.class, () -> dao.inserir(conexao, novoVeiculo(null)));

        Dono fantasma = new Dono(999_999L, "Fantasma", null, null, null);
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.inserir(conexao, novoVeiculo(fantasma)));
        assertEquals(ViolacaoIntegridadeException.Tipo.REFERENCIA_INEXISTENTE, ex.getTipo());
        assertEquals("fk_veiculo_dono", ex.getRestricao());
    }

    @Test
    void naoExcluiVeiculoComEstadia() {
        Veiculo v = veiculoSalvo();
        new EstadiaDaoJdbc().inserir(conexao, novaEntrada(v, administradorSalvo(), LocalDateTime.of(2026, 12, 1, 8, 0)));
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.excluir(conexao, v.getId()));
        assertEquals("fk_estadia_veiculo", ex.getRestricao());
    }
}
