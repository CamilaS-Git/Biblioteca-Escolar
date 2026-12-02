package bibliotecaLeMais.dao;

import bibliotecaLeMais.enums.Perfil;
import bibliotecaLeMais.enums.StatusExemplar;
import bibliotecaLeMais.model.Emprestimo;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.model.Usuario;
import bibliotecaLeMais.util.ConexaoH2;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class EmprestimoDAO {
    private static final String CONSULTA_EMPRESTIMOS = "SELECT e.id AS emprestimo_id, "
            + "e.data_limite_devolver, e.data_devolucao, e.multa, e.renovacoes, "
            + "x.id AS exemplar_id, x.codigo AS exemplar_codigo, x.status AS exemplar_status, "
            + "l.id AS livro_id, l.titulo AS livro_titulo, l.autor AS livro_autor, "
            + "u.id AS usuario_id, u.nome AS usuario_nome, u.email AS usuario_email, "
            + "u.senha AS usuario_senha, u.perfil AS usuario_perfil, u.telefone AS usuario_telefone "
            + "FROM emprestimos e JOIN exemplares x ON x.id = e.exemplar_id "
            + "JOIN livros l ON l.id = x.livro_id JOIN usuarios u ON u.id = e.usuario_id ";

    public Emprestimo salvar(Emprestimo emprestimo) {
        return salvar(emprestimo, null);
    }

    public Emprestimo salvar(Emprestimo emprestimo, Integer reservaId) {
        String sql = "INSERT INTO emprestimos "
                + "(exemplar_id, usuario_id, data_limite_devolver, multa, renovacoes) VALUES (?, ?, ?, ?, ?)";
        String atualizarExemplar = "UPDATE exemplares SET status = ? WHERE id = ? AND status <> ?";
        String encerrarReserva = "UPDATE reservas SET ativa = FALSE WHERE id = ? AND ativa = TRUE";
        try (Connection conexao = ConexaoH2.conectar()) {
            conexao.setAutoCommit(false);
            try (PreparedStatement exemplarStatement = conexao.prepareStatement(atualizarExemplar);
                 PreparedStatement statement = conexao.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                exemplarStatement.setString(1, StatusExemplar.EMPRESTADO.name());
                exemplarStatement.setInt(2, emprestimo.getExemplar().getId());
                exemplarStatement.setString(3, StatusExemplar.EMPRESTADO.name());
                if (exemplarStatement.executeUpdate() != 1) {
                    throw new IllegalStateException("Exemplar indisponível.");
                }

                statement.setInt(1, emprestimo.getExemplar().getId());
                statement.setInt(2, emprestimo.getUsuario().getId());
                statement.setDate(3, Date.valueOf(emprestimo.getDataLimiteDevolver()));
                statement.setDouble(4, emprestimo.getMulta());
                statement.setInt(5, emprestimo.getRenovacoes());
                statement.executeUpdate();
                emprestimo.setId(DaoSupport.idGerado(statement));

                if (reservaId != null) {
                    try (PreparedStatement reservaStatement = conexao.prepareStatement(encerrarReserva)) {
                        reservaStatement.setInt(1, reservaId);
                        if (reservaStatement.executeUpdate() != 1) {
                            throw new IllegalStateException("A reserva não está mais ativa.");
                        }
                    }
                }

                conexao.commit();
                emprestimo.getExemplar().setStatus(StatusExemplar.EMPRESTADO);
                return emprestimo;
            } catch (SQLException | RuntimeException e) {
                conexao.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("registrar o empréstimo", e);
        }
    }

    public Emprestimo buscarAtivoPorExemplar(int exemplarId) {
        String sql = CONSULTA_EMPRESTIMOS + "WHERE e.exemplar_id = ? AND e.data_devolucao IS NULL";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, exemplarId);
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next() ? mapear(resultado) : null;
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("buscar o empréstimo ativo", e);
        }
    }

    public List<Emprestimo> listarAtivosPorUsuario(int usuarioId) {
        return listarAtivos(usuarioId);
    }

    public List<Emprestimo> listarAtivos() {
        return listarAtivos(null);
    }

    private List<Emprestimo> listarAtivos(Integer usuarioId) {
        List<Emprestimo> emprestimos = new ArrayList<>();
        String sql = CONSULTA_EMPRESTIMOS + (usuarioId == null ? "WHERE" : "WHERE e.usuario_id = ? AND")
                + " e.data_devolucao IS NULL ORDER BY e.data_limite_devolver, e.id";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            if (usuarioId != null) {
                statement.setInt(1, usuarioId);
            }
            try (ResultSet resultado = statement.executeQuery()) {
                while (resultado.next()) {
                    emprestimos.add(mapear(resultado));
                }
            }
            return emprestimos;
        } catch (SQLException e) {
            throw DaoSupport.erro("listar os empréstimos ativos", e);
        }
    }

    public int contarAtivosPorUsuario(int usuarioId) {
        String sql = "SELECT COUNT(*) FROM emprestimos WHERE usuario_id = ? AND data_devolucao IS NULL";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, usuarioId);
            try (ResultSet resultado = statement.executeQuery()) {
                resultado.next();
                return resultado.getInt(1);
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("contar os empréstimos ativos", e);
        }
    }

    public List<Emprestimo> listarAtrasos() {
        List<Emprestimo> emprestimos = new ArrayList<>();
        String sql = CONSULTA_EMPRESTIMOS + "WHERE e.data_devolucao IS NULL "
                + "AND e.data_limite_devolver < CURRENT_DATE ORDER BY e.data_limite_devolver";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql);
             ResultSet resultado = statement.executeQuery()) {
            while (resultado.next()) {
                emprestimos.add(mapear(resultado));
            }
            return emprestimos;
        } catch (SQLException e) {
            throw DaoSupport.erro("listar os empréstimos atrasados", e);
        }
    }

    public boolean renovar(int emprestimoId, LocalDate novaDataLimite) {
        String sql = "UPDATE emprestimos SET data_limite_devolver = ?, renovacoes = renovacoes + 1 "
                + "WHERE id = ? AND data_devolucao IS NULL AND renovacoes < 1";
        try (Connection conexao = ConexaoH2.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(novaDataLimite));
            statement.setInt(2, emprestimoId);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw DaoSupport.erro("renovar o empréstimo", e);
        }
    }

    public void registrarDevolucao(Emprestimo emprestimo, LocalDate dataDevolucao, double multa,
                                    StatusExemplar statusExemplar) {
        String atualizarEmprestimo = "UPDATE emprestimos SET data_devolucao = ?, multa = ? "
                + "WHERE id = ? AND data_devolucao IS NULL";
        String atualizarExemplar = "UPDATE exemplares SET status = ? WHERE id = ?";
        try (Connection conexao = ConexaoH2.conectar()) {
            conexao.setAutoCommit(false);
            try (PreparedStatement emprestimoStatement = conexao.prepareStatement(atualizarEmprestimo);
                 PreparedStatement exemplarStatement = conexao.prepareStatement(atualizarExemplar)) {
                emprestimoStatement.setDate(1, Date.valueOf(dataDevolucao));
                emprestimoStatement.setDouble(2, multa);
                emprestimoStatement.setInt(3, emprestimo.getId());
                if (emprestimoStatement.executeUpdate() != 1) {
                    throw new IllegalStateException("O empréstimo já foi encerrado.");
                }
                exemplarStatement.setString(1, statusExemplar.name());
                exemplarStatement.setInt(2, emprestimo.getExemplar().getId());
                exemplarStatement.executeUpdate();
                conexao.commit();
                emprestimo.setDataDevolucao(dataDevolucao);
                emprestimo.setMulta(multa);
                emprestimo.getExemplar().setStatus(statusExemplar);
            } catch (SQLException | RuntimeException e) {
                conexao.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw DaoSupport.erro("registrar a devolução", e);
        }
    }

    private Emprestimo mapear(ResultSet resultado) throws SQLException {
        Livro livro = new Livro(resultado.getInt("livro_id"), resultado.getString("livro_titulo"),
                resultado.getString("livro_autor"));
        Exemplar exemplar = new Exemplar(resultado.getInt("exemplar_id"),
                resultado.getString("exemplar_codigo"), livro);
        exemplar.setStatus(StatusExemplar.valueOf(resultado.getString("exemplar_status")));
        Usuario usuario = new Usuario(resultado.getInt("usuario_id"), resultado.getString("usuario_nome"),
                resultado.getString("usuario_email"), resultado.getString("usuario_senha"),
                Perfil.valueOf(resultado.getString("usuario_perfil")), resultado.getString("usuario_telefone"));
        Emprestimo emprestimo = new Emprestimo(exemplar, usuario,
                resultado.getDate("data_limite_devolver").toLocalDate());
        emprestimo.setId(resultado.getInt("emprestimo_id"));
        Date dataDevolucao = resultado.getDate("data_devolucao");
        if (dataDevolucao != null) {
            emprestimo.setDataDevolucao(dataDevolucao.toLocalDate());
        }
        emprestimo.setMulta(resultado.getDouble("multa"));
        emprestimo.setRenovacoes(resultado.getInt("renovacoes"));
        return emprestimo;
    }
}