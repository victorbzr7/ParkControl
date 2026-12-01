package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.AdministradorDao;
import com.parkcontrol.sge.model.Administrador;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AdministradorDaoJdbc implements AdministradorDao {

    private static final String SELECT = "SELECT id, nome, cpf, email, login, senha_hash FROM administrador";

    @Override
    public Administrador inserir(Connection conexao, Administrador a) {
        String sql = "INSERT INTO administrador (nome, cpf, email, login, senha_hash) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.getNome());
            ps.setString(2, a.getCpf());
            ps.setString(3, a.getEmail());
            ps.setString(4, a.getLogin());
            ps.setString(5, a.getSenhaHash());
            ps.executeUpdate();
            a.setId(JdbcUtil.idGerado(ps));
            return a;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("cadastrar administrador", e);
        }
    }

    @Override
    public boolean atualizar(Connection conexao, Administrador a) {
        String sql = "UPDATE administrador SET nome = ?, cpf = ?, email = ?, login = ? WHERE id = ?";
        try (PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setString(1, a.getNome());
            ps.setString(2, a.getCpf());
            ps.setString(3, a.getEmail());
            ps.setString(4, a.getLogin());
            ps.setLong(5, JdbcUtil.exigirId(a.getId(), "Administrador"));
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("atualizar administrador", e);
        }
    }

    @Override
    public boolean atualizarSenha(Connection conexao, long id, String senhaHash) {
        try (PreparedStatement ps = conexao.prepareStatement("UPDATE administrador SET senha_hash = ? WHERE id = ?")) {
            ps.setString(1, senhaHash);
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("alterar a senha do administrador", e);
        }
    }

    @Override
    public boolean excluir(Connection conexao, long id) {
        try (PreparedStatement ps = conexao.prepareStatement("DELETE FROM administrador WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("excluir administrador", e);
        }
    }

    @Override
    public Optional<Administrador> buscarPorId(Connection conexao, long id) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw TradutorSql.traduzir("buscar administrador", e);
        }
    }

    @Override
    public Optional<Administrador> buscarPorLogin(Connection conexao, String login) {
        return buscarUm(conexao, SELECT + " WHERE login = ?", login, "buscar administrador por login");
    }

    @Override
    public Optional<Administrador> buscarPorCpf(Connection conexao, String cpf) {
        return buscarUm(conexao, SELECT + " WHERE cpf = ?", cpf, "buscar administrador por CPF");
    }

    @Override
    public List<Administrador> listarTodos(Connection conexao) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " ORDER BY nome");
             ResultSet rs = ps.executeQuery()) {
            List<Administrador> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("listar administradores", e);
        }
    }

    private Optional<Administrador> buscarUm(Connection conexao, String sql, String parametro, String operacao) {
        try (PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setString(1, parametro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw TradutorSql.traduzir(operacao, e);
        }
    }

    private static Administrador mapear(ResultSet rs) throws SQLException {
        return new Administrador(rs.getLong("id"), rs.getString("nome"), rs.getString("cpf"),
                rs.getString("email"), rs.getString("login"), rs.getString("senha_hash"));
    }
}
