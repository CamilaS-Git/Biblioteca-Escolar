package bibliotecaLeMais.dao;

import bibliotecaLeMais.enums.Perfil;
import bibliotecaLeMais.model.Usuario;
import bibliotecaLeMais.util.ConexaoH2;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UsuarioDAO {
    public Usuario salvar(Usuario usuario) {
        String sql = "INSERT INTO usuarios (nome, email, senha, perfil, telefone) VALUES (?, ?, ?, ?, ?)";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, usuario.getNome());
            statement.setString(2, usuario.getEmail());
            statement.setString(3, usuario.getSenha());
            statement.setString(4, usuario.getPerfil().name());
            statement.setString(5, usuario.getTelefone());
            statement.executeUpdate();
            usuario.setId(DaoSupport.idGerado(statement));
            return usuario;
        } catch (SQLException e) {
            throw DaoSupport.erro("cadastrar o usuário", e);
        }
    }

    public Usuario buscarPorEmailESenha(String email, String senha) {
        String sql = "SELECT id, nome, email, senha, perfil, telefone FROM usuarios "
                + "WHERE LOWER(email) = LOWER(?) AND senha = ?";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setString(1, email);
            statement.setString(2, senha);
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next() ? mapear(resultado) : null;
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("buscar o usuário", e);
        }
    }

    public Usuario buscarPorId(int id) {
        String sql = "SELECT id, nome, email, senha, perfil, telefone FROM usuarios WHERE id = ?";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next() ? mapear(resultado) : null;
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("buscar o usuário", e);
        }
    }

    public Usuario atualizarPerfil(Usuario usuario) {
        String sql = "UPDATE usuarios SET nome = ?, telefone = ? WHERE id = ?";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setString(1, usuario.getNome());
            statement.setString(2, usuario.getTelefone());
            statement.setInt(3, usuario.getId());
            if (statement.executeUpdate() != 1) {
                throw new IllegalArgumentException("Usuário não encontrado.");
            }
            return usuario;
        } catch (SQLException e) {
            throw DaoSupport.erro("atualizar o perfil", e);
        }
    }

    private Usuario mapear(ResultSet resultado) throws SQLException {
        return new Usuario(resultado.getInt("id"), resultado.getString("nome"),
                resultado.getString("email"), resultado.getString("senha"),
                Perfil.valueOf(resultado.getString("perfil")), resultado.getString("telefone"));
    }
}