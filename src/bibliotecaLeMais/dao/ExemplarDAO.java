package bibliotecaLeMais.dao;

import bibliotecaLeMais.enums.StatusExemplar;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.util.ConexaoH2;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ExemplarDAO {
    private static final String CONSULTA_EXEMPLARES = "SELECT e.id AS exemplar_id, e.codigo, e.status, "
            + "l.id AS livro_id, l.titulo, l.autor FROM exemplares e "
            + "JOIN livros l ON l.id = e.livro_id ";

    public Exemplar salvar(Exemplar exemplar) {
        String sql = "INSERT INTO exemplares (codigo, livro_id, status) VALUES (?, ?, ?)";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, exemplar.getCodigo());
            statement.setInt(2, exemplar.getLivro().getId());
            statement.setString(3, exemplar.getStatus().name());
            statement.executeUpdate();
            exemplar.setId(DaoSupport.idGerado(statement));
            return exemplar;
        } catch (SQLException e) {
            throw DaoSupport.erro("cadastrar o exemplar", e);
        }
    }

    public Exemplar buscarPorId(int id) {
        String sql = CONSULTA_EXEMPLARES + "WHERE e.id = ?";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next() ? mapear(resultado) : null;
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("buscar o exemplar", e);
        }
    }

    public List<Exemplar> listar() {
        List<Exemplar> exemplares = new ArrayList<>();
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(CONSULTA_EXEMPLARES + "ORDER BY e.id");
             ResultSet resultado = statement.executeQuery()) {
            while (resultado.next()) {
                exemplares.add(mapear(resultado));
            }
            return exemplares;
        } catch (SQLException e) {
            throw DaoSupport.erro("listar os exemplares", e);
        }
    }

    public void atualizarStatus(int id, StatusExemplar status) {
        String sql = "UPDATE exemplares SET status = ? WHERE id = ?";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, id);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Exemplar não encontrado.");
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("atualizar o status do exemplar", e);
        }
    }

    private Exemplar mapear(ResultSet resultado) throws SQLException {
        Livro livro = new Livro(resultado.getInt("livro_id"), resultado.getString("titulo"),
                resultado.getString("autor"));
        Exemplar exemplar = new Exemplar(resultado.getInt("exemplar_id"), resultado.getString("codigo"), livro);
        exemplar.setStatus(StatusExemplar.valueOf(resultado.getString("status")));
        return exemplar;
    }
}