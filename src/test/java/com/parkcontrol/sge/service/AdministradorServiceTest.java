package com.parkcontrol.sge.service;

import com.parkcontrol.sge.dao.GerenciadorTransacao;
import com.parkcontrol.sge.dao.PersistenciaException;
import com.parkcontrol.sge.dao.TrabalhoBanco;
import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.util.HashSenha;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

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
                new Administrador(null, "Ryan Teles", "52998224725",
                        "ryan@email.com", "ryan", "hash-antigo"));
        sessao.iniciar(admin);
        service = new AdministradorService(transacao, administradorDao, sessao);
    }

    @Test
    void cadastraAdministradorComSenhaHash() {
        char[] senha = "Senha123".toCharArray();
        char[] senhaOriginal = senha.clone(); // o service apaga o array recebido
        long id = service.cadastrar("Ana Silva", "11144477735", "ana@email.com", "ana", senha);
        Administrador cadastrado = administradorDao.dados.get(id);
        assertNotNull(cadastrado);
        assertEquals("Ana Silva", cadastrado.getNome());
        assertTrue(HashSenha.verificar(senhaOriginal, cadastrado.getSenhaHash()));
        assertTrue(transacao.transacoes > 0);
    }

    @Test
    void naoPermiteCadastrarCpfDuplicado() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.cadastrar("Outro Admin", "529.982.247-25", "outro@email.com",
                        "outro", "Senha123".toCharArray()));
        assertTrue(ex.getMessage().contains("CPF"));
    }

    @Test
    void naoPermiteCadastrarLoginDuplicado() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.cadastrar("Outro Admin", "11144477735", "outro@email.com",
                        "ryan", "Senha123".toCharArray()));
        assertTrue(ex.getMessage().contains("login"));
    }

    @Test
    void listaCopiasSemExporHashSemAlterarObjetosDoDao() {
        Administrador ana = administradorDao.inserir(null,
                new Administrador(null, "Ana", "11144477735", "ana@email.com", "ana", "hash-secreto"));
        var administradores = service.listarTodos();
        assertEquals(2, administradores.size());
        administradores.forEach(a -> assertNull(a.getSenhaHash()));
        assertNotSame(admin, administradores.get(0));
        assertEquals("hash-antigo", admin.getSenhaHash());
        assertEquals("hash-secreto", ana.getSenhaHash());
    }

    @Test
    void editaOsPropriosDadosENormalizaCpf() {
        service.editar(admin.getId(), "Ryan Atualizado", "529.982.247-25", "novo@email.com", "ryan");
        Administrador atualizado = administradorDao.dados.get(admin.getId());
        assertEquals("Ryan Atualizado", atualizado.getNome());
        assertEquals("novo@email.com", atualizado.getEmail());
        assertEquals("52998224725", atualizado.getCpf());
    }

    @Test
    void edicaoDosPropriosDadosAtualizaASessaoSemOHash() {
        service.editar(admin.getId(), "Ryan Atualizado", "52998224725", "novo@email.com", "ryan.novo");
        Administrador logado = sessao.exigirAdministrador();
        assertEquals(admin.getId(), logado.getId());
        assertEquals("Ryan Atualizado", logado.getNome());
        assertEquals("novo@email.com", logado.getEmail());
        assertEquals("ryan.novo", logado.getLogin());
        assertNull(logado.getSenhaHash());
        assertEquals("hash-antigo", administradorDao.dados.get(admin.getId()).getSenhaHash());
    }

    @Test
    void sessaoNaoMudaSeOCommitFalhar() {
        GerenciadorTransacao commitFalha = new GerenciadorTransacao() {
            @Override
            public <T> T emTransacao(TrabalhoBanco<T> trabalho) {
                trabalho.executar(null);
                throw new PersistenciaException("falha no commit");
            }

            @Override
            public <T> T semTransacao(TrabalhoBanco<T> trabalho) {
                return trabalho.executar(null);
            }
        };
        AdministradorService comFalha = new AdministradorService(commitFalha, administradorDao, sessao);
        assertThrows(PersistenciaException.class, () -> comFalha.editar(admin.getId(), "Ryan Atualizado",
                "52998224725", "novo@email.com", "ryan.novo"));
        assertEquals("Ryan Teles", sessao.exigirAdministrador().getNome());
        assertEquals("ryan", sessao.exigirAdministrador().getLogin());
    }

    @Test
    void sessaoEncerradaOuTrocadaNaoERestauradaPelaEdicao() {
        sessao.encerrar();
        sessao.atualizar(admin);
        assertFalse(sessao.isAutenticado());

        Administrador ana = new Administrador(99L, "Ana", "11144477735", "ana@email.com", "ana", "hash");
        sessao.iniciar(ana);
        sessao.atualizar(admin);
        assertEquals("ana", sessao.exigirAdministrador().getLogin());
    }

    @Test
    void rejeitaCpfInvalidoEEmailInvalidoNaEdicao() {
        assertThrows(RegraNegocioException.class, () -> service.editar(admin.getId(), "Ryan",
                "12345678900", "novo@email.com", "ryan"));
        assertThrows(RegraNegocioException.class, () -> service.editar(admin.getId(), "Ryan",
                "52998224725", "email-invalido", "ryan"));
    }

    @Test
    void naoPermiteEditarOutroAdministrador() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.editar(999L, "Outro", "11144477735", "outro@email.com", "outro"));
        assertTrue(ex.getMessage().contains("próprios dados"));
    }

    @Test
    void naoPermiteExcluirPropriaConta() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.excluir(admin.getId()));
        assertTrue(ex.getMessage().contains("própria conta"));
        assertTrue(administradorDao.dados.containsKey(admin.getId()));
    }

    @Test
    void permiteExcluirOutroAdministrador() {
        Administrador outro = administradorDao.inserir(null,
                new Administrador(null, "Ana", "11144477735", "ana@email.com", "ana", "hash"));
        service.excluir(outro.getId());
        assertFalse(administradorDao.dados.containsKey(outro.getId()));
    }

    @Test
    void aceitaCpfMascaradoETrimaCampos() {
        long id = service.cadastrar(" Ana ", " 111.444.777-35 ", " ana@email.com ",
                " ana ", "Senha123".toCharArray());
        Administrador salvo = administradorDao.dados.get(id);
        assertEquals("11144477735", salvo.getCpf());
        assertEquals("ana@email.com", salvo.getEmail());
        assertEquals("ana", salvo.getLogin());
        assertEquals("Ana", salvo.getNome());
    }

    @Test
    void rejeitaCpfInvalidoAntesDaConsulta() {
        int transacoesAntes = transacao.transacoes;
        assertThrows(RegraNegocioException.class, () -> service.cadastrar("Ana", "12345678900",
                "ana@email.com", "ana", "Senha123".toCharArray()));
        assertEquals(transacoesAntes, transacao.transacoes);
    }

    @Test
    void rejeitaEmailInvalidoETrimaEmailValido() {
        assertThrows(RegraNegocioException.class, () -> service.cadastrar("Ana", "11144477735",
                "ana-email.com", "ana", "Senha123".toCharArray()));
        long id = service.cadastrar("Ana", "11144477735", "  ana@email.com  ",
                "ana", "Senha123".toCharArray());
        assertEquals("ana@email.com", administradorDao.dados.get(id).getEmail());
    }

    @Test
    void rejeitaSenhaComMenosDeOitoCaracteres() {
        assertThrows(RegraNegocioException.class, () -> service.cadastrar("Ana", "11144477735",
                "ana@email.com", "ana", "1234567".toCharArray()));
    }

    @Test
    void rejeitaCampoObrigatorioVazioOuNuloNoCadastro() {
        for (String vazio : new String[]{null, "", "   "}) {
            assertCampoObrigatorio(() -> cadastrar(vazio, "11144477735", "ana@email.com", "ana", "Senha123"));
            assertCampoObrigatorio(() -> cadastrar("Ana", vazio, "ana@email.com", "ana", "Senha123"));
            assertCampoObrigatorio(() -> cadastrar("Ana", "11144477735", vazio, "ana", "Senha123"));
            assertCampoObrigatorio(() -> cadastrar("Ana", "11144477735", "ana@email.com", vazio, "Senha123"));
        }
        assertCampoObrigatorio(() -> cadastrar("Ana", "11144477735", "ana@email.com", "ana", null));
        assertCampoObrigatorio(() -> cadastrar("Ana", "11144477735", "ana@email.com", "ana", ""));
        assertEquals(1, administradorDao.dados.size());
    }

    private void cadastrar(String nome, String cpf, String email, String login, String senha) {
        service.cadastrar(nome, cpf, email, login, senha == null ? null : senha.toCharArray());
    }

    private static void assertCampoObrigatorio(Executable operacao) {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class, operacao);
        assertEquals("Preencha todos os campos.", ex.getMessage());
    }

    @Test
    void rejeitaCamposAcimaDosLimites() {
        assertThrows(RegraNegocioException.class, () -> service.cadastrar("n".repeat(101),
                "11144477735", "ana@email.com", "ana", "Senha123".toCharArray()));
        assertThrows(RegraNegocioException.class, () -> service.cadastrar("Ana", "11144477735",
                "a".repeat(145) + "@b.com", "ana", "Senha123".toCharArray()));
        assertThrows(RegraNegocioException.class, () -> service.cadastrar("Ana", "11144477735",
                "ana@email.com", "l".repeat(51), "Senha123".toCharArray()));
    }

    @Test
    void converteDuplicidadesDoBancoAoCadastrar() {
        String[][] casos = {
                {"uk_administrador_cpf", "CPF"},
                {"uk_administrador_email", "e-mail"},
                {"uk_administrador_login", "login"}
        };
        for (String[] caso : casos) {
            administradorDao.violacaoNaInsercao = new ViolacaoIntegridadeException("duplicado",
                    ViolacaoIntegridadeException.Tipo.DUPLICADO, caso[0], null);
            RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                    () -> service.cadastrar("Ana", "11144477735", "ana@email.com", "ana",
                            "Senha123".toCharArray()));
            assertTrue(ex.getMessage().contains(caso[1]));
        }
    }

    @Test
    void converteDuplicidadeDoBancoDuranteEdicao() {
        administradorDao.violacaoNaAtualizacao = new ViolacaoIntegridadeException("duplicado",
                ViolacaoIntegridadeException.Tipo.DUPLICADO, "uk_administrador_email", null);
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.editar(admin.getId(), "Ryan", "52998224725", "novo@email.com", "ryan"));
        assertTrue(ex.getMessage().contains("e-mail"));
    }
}
