package bibliotecaLeMais.dao;

import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.util.ConexaoH2;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LivroDAO {
    public Livro salvar(Livro livro) {
        String sql = "INSERT INTO livros (titulo, autor) VALUES (?, ?)";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, livro.getTitulo());
            statement.setString(2, livro.getAutor());
            statement.executeUpdate();
            livro.setId(DaoSupport.idGerado(statement));
            return livro;
        } catch (SQLException e) {
            throw DaoSupport.erro("cadastrar o livro", e);
        }
    }

    public Livro buscarPorId(int id) {
        String sql = "SELECT id, titulo, autor FROM livros WHERE id = ?";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next() ? mapear(resultado) : null;
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("buscar o livro", e);
        }
    }

    public List<Livro> listar() {
        String sql = "SELECT id, titulo, autor FROM livros ORDER BY titulo, id";
        List<Livro> livros = new ArrayList<>();
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql);
             ResultSet resultado = statement.executeQuery()) {
            while (resultado.next()) {
                livros.add(mapear(resultado));
            }
            return livros;
        } catch (SQLException e) {
            throw DaoSupport.erro("listar os livros", e);
        }
    }

    public List<Livro> buscar(String termo) {
        String sql = "SELECT id, titulo, autor FROM livros "
                + "WHERE LOWER(titulo) LIKE ? OR LOWER(autor) LIKE ? ORDER BY titulo, id";
        List<Livro> livros = new ArrayList<>();
        String padrao = "%" + termo.toLowerCase(Locale.ROOT) + "%";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setString(1, padrao);
            statement.setString(2, padrao);
            try (ResultSet resultado = statement.executeQuery()) {
                while (resultado.next()) {
                    livros.add(mapear(resultado));
                }
            }
            return livros;
        } catch (SQLException e) {
            throw DaoSupport.erro("buscar livros", e);
        }
    }

    private Livro mapear(ResultSet resultado) throws SQLException {
        return new Livro(resultado.getInt("id"), resultado.getString("titulo"), resultado.getString("autor"));
    }
}