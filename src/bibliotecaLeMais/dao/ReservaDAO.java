package bibliotecaLeMais.dao;

import bibliotecaLeMais.enums.Perfil;
import bibliotecaLeMais.enums.StatusExemplar;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.model.Reserva;
import bibliotecaLeMais.model.Usuario;
import bibliotecaLeMais.util.ConexaoH2;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReservaDAO {
    private static final String CONSULTA_RESERVAS = "SELECT r.id AS reserva_id, r.ativa, "
            + "x.id AS exemplar_id, x.codigo AS exemplar_codigo, x.status AS exemplar_status, "
            + "l.id AS livro_id, l.titulo AS livro_titulo, l.autor AS livro_autor, "
            + "u.id AS usuario_id, u.nome AS usuario_nome, u.email AS usuario_email, "
            + "u.senha AS usuario_senha, u.perfil AS usuario_perfil, u.telefone AS usuario_telefone "
            + "FROM reservas r JOIN exemplares x ON x.id = r.exemplar_id "
            + "JOIN livros l ON l.id = x.livro_id JOIN usuarios u ON u.id = r.usuario_id ";

    public Reserva salvar(Reserva reserva) {
        String sql = "INSERT INTO reservas (exemplar_id, usuario_id, ativa) VALUES (?, ?, TRUE)";
        String atualizarExemplar = "UPDATE exemplares SET status = ? WHERE id = ? AND status = ?";
        try (Connection conexao = ConexaoH2.conectar()) {
            conexao.setAutoCommit(false);
            try (PreparedStatement statement = conexao.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                statement.setInt(1, reserva.getExemplar().getId());
                statement.setInt(2, reserva.getUsuario().getId());
                statement.executeUpdate();
                reserva.setIdReserva(DaoSupport.idGerado(statement));

                if (reserva.getExemplar().getStatus() == StatusExemplar.DISPONIVEL) {
                    try (PreparedStatement exemplarStatement = conexao.prepareStatement(atualizarExemplar)) {
                        exemplarStatement.setString(1, StatusExemplar.RESERVADO.name());
                        exemplarStatement.setInt(2, reserva.getExemplar().getId());
                        exemplarStatement.setString(3, StatusExemplar.DISPONIVEL.name());
                        if (exemplarStatement.executeUpdate() != 1) {
                            throw new IllegalStateException("O exemplar não está mais disponível.");
                        }
                    }
                    reserva.getExemplar().setStatus(StatusExemplar.RESERVADO);
                }

                conexao.commit();
                return reserva;
            } catch (SQLException | RuntimeException e) {
                conexao.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("registrar a reserva", e);
        }
    }

    public Reserva buscarAtivaPorExemplar(int exemplarId) {
        String sql = CONSULTA_RESERVAS + "WHERE r.exemplar_id = ? AND r.ativa = TRUE ORDER BY r.id";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, exemplarId);
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next() ? mapear(resultado) : null;
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("buscar a reserva ativa", e);
        }
    }

    public Reserva buscarPorId(int id) {
        String sql = CONSULTA_RESERVAS + "WHERE r.id = ?";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next() ? mapear(resultado) : null;
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("buscar a reserva", e);
        }
    }

    public int contarAtivasPorUsuario(int usuarioId) {
        String sql = "SELECT COUNT(*) FROM reservas WHERE usuario_id = ? AND ativa = TRUE";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, usuarioId);
            try (ResultSet resultado = statement.executeQuery()) {
                resultado.next();
                return resultado.getInt(1);
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("contar as reservas ativas", e);
        }
    }

    public List<Reserva> listarPorUsuario(int usuarioId) {
        List<Reserva> reservas = new ArrayList<>();
        String sql = CONSULTA_RESERVAS + "WHERE r.usuario_id = ? ORDER BY r.id";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, usuarioId);
            try (ResultSet resultado = statement.executeQuery()) {
                while (resultado.next()) {
                    reservas.add(mapear(resultado));
                }
            }
            return reservas;
        } catch (SQLException e) {
            throw DaoSupport.erro("listar as reservas", e);
        }
    }

    public boolean existeAtivaPorExemplar(int exemplarId) {
        String sql = "SELECT COUNT(*) FROM reservas WHERE exemplar_id = ? AND ativa = TRUE";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, exemplarId);
            try (ResultSet resultado = statement.executeQuery()) {
                resultado.next();
                return resultado.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("verificar reservas ativas", e);
        }
    }

    public void encerrar(int reservaId) {
        String sql = "UPDATE reservas SET ativa = FALSE WHERE id = ? AND ativa = TRUE";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, reservaId);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Reserva não encontrada ou já encerrada.");
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("encerrar a reserva", e);
        }
    }

    private Reserva mapear(ResultSet resultado) throws SQLException {
        Livro livro = new Livro(resultado.getInt("livro_id"), resultado.getString("livro_titulo"),
                resultado.getString("livro_autor"));
        Exemplar exemplar = new Exemplar(resultado.getInt("exemplar_id"),
                resultado.getString("exemplar_codigo"), livro);
        exemplar.setStatus(StatusExemplar.valueOf(resultado.getString("exemplar_status")));
        Usuario usuario = new Usuario(resultado.getInt("usuario_id"), resultado.getString("usuario_nome"),
                resultado.getString("usuario_email"), resultado.getString("usuario_senha"),
                Perfil.valueOf(resultado.getString("usuario_perfil")), resultado.getString("usuario_telefone"));
        Reserva reserva = new Reserva(resultado.getInt("reserva_id"), usuario, exemplar);
        reserva.setAtiva(resultado.getBoolean("ativa"));
        return reserva;
    }
}