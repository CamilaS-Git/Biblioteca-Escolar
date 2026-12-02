package bibliotecaLeMais.util;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class DemoDataSeeder {
    private static final String CHAVE_SEMENTE = "dados-demonstrativos-v1";
    private static final String[][] LIVROS = {
            {"O Pequeno Príncipe", "Antoine de Saint-Exupéry"},
            {"Dom Casmurro", "Machado de Assis"},
            {"A Revolução dos Bichos", "George Orwell"},
            {"Harry Potter e a Pedra Filosofal", "J. K. Rowling"},
            {"O Hobbit", "J. R. R. Tolkien"},
            {"A Bolsa Amarela", "Lygia Bojunga"},
            {"Capitães da Areia", "Jorge Amado"},
            {"1984", "George Orwell"},
            {"A Menina que Roubava Livros", "Markus Zusak"},
            {"Percy Jackson e o Ladrão de Raios", "Rick Riordan"}
    };
    private static final int[] QUANTIDADES = {3, 2, 4, 1, 3, 2, 4, 2, 3, 1};

    private DemoDataSeeder() {
    }

    public static boolean popularSeNecessario() {
        try (Connection conexao = ConexaoH2.conectar()) {
            try (Statement statement = conexao.createStatement()) {
                statement.execute("CREATE TABLE IF NOT EXISTS biblioteca_demo_seed ("
                        + "chave VARCHAR(80) PRIMARY KEY, criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            }
            if (jaPopular(conexao)) {
                return false;
            }

            conexao.setAutoCommit(false);
            try {
                int alunoId = garantirUsuario(conexao, "Ana Demonstração", "aluno.demo@biblioteca.local",
                        "AlunoDemo2026!", "ALUNO", "11999990001");
                int outroAlunoId = garantirUsuario(conexao, "Bruno Demonstração", "aluno2.demo@biblioteca.local",
                        "AlunoDemo2026!", "ALUNO", "11999990002");
                garantirUsuario(conexao, "Bibliotecário de Demonstração", "bibliotecario.demo@biblioteca.local",
                        "BiblioDemo2026!", "BIBLIOTECARIO", "1133330000");

                List<List<Integer>> exemplaresPorLivro = new ArrayList<>();
                for (int i = 0; i < LIVROS.length; i++) {
                    int livroId = garantirLivro(conexao, LIVROS[i][0], LIVROS[i][1]);
                    exemplaresPorLivro.add(criarExemplares(conexao, livroId, QUANTIDADES[i]));
                }

                LocalDate hoje = LocalDate.now();
                int venceEmDoisDias = exemplaresPorLivro.get(0).get(0);
                int vencido = exemplaresPorLivro.get(1).get(0);
                int prazoNormal = exemplaresPorLivro.get(5).get(0);
                int jaRenovado = exemplaresPorLivro.get(4).get(0);
                int reservado = exemplaresPorLivro.get(2).get(0);
                int devolvidoComMulta = exemplaresPorLivro.get(6).get(0);

                emprestarExemplar(conexao, venceEmDoisDias, alunoId, hoje.plusDays(2), 0, null, 0);
                emprestarExemplar(conexao, vencido, alunoId, hoje.minusDays(3), 0, null, 0);
                emprestarExemplar(conexao, prazoNormal, alunoId, hoje.plusDays(5), 0, null, 0);
                emprestarExemplar(conexao, jaRenovado, outroAlunoId, hoje.plusDays(4), 1, null, 0);
                atualizarStatus(conexao, reservado, "RESERVADO");
                criarReserva(conexao, reservado, outroAlunoId);
                emprestarExemplar(conexao, devolvidoComMulta, outroAlunoId, hoje.minusDays(5), 0, hoje, 10.00);

                try (PreparedStatement statement = conexao.prepareStatement(
                        "INSERT INTO biblioteca_demo_seed (chave) VALUES (?)")) {
                    statement.setString(1, CHAVE_SEMENTE);
                    statement.executeUpdate();
                }
                conexao.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                conexao.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Não foi possível incluir os dados demonstrativos: " + e.getMessage(), e);
        }
    }

    private static boolean jaPopular(Connection conexao) throws SQLException {
        try (PreparedStatement statement = conexao.prepareStatement(
                "SELECT 1 FROM biblioteca_demo_seed WHERE chave = ?")) {
            statement.setString(1, CHAVE_SEMENTE);
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next();
            }
        }
    }

    private static int garantirUsuario(Connection conexao, String nome, String email, String senha,
                                       String perfil, String telefone) throws SQLException {
        try (PreparedStatement consulta = conexao.prepareStatement("SELECT id FROM usuarios WHERE email = ?")) {
            consulta.setString(1, email);
            try (ResultSet resultado = consulta.executeQuery()) {
                if (resultado.next()) {
                    return resultado.getInt("id");
                }
            }
        }
        String sql = "INSERT INTO usuarios (nome, email, senha, perfil, telefone) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, nome);
            statement.setString(2, email);
            statement.setString(3, senha);
            statement.setString(4, perfil);
            statement.setString(5, telefone);
            statement.executeUpdate();
            return idGerado(statement);
        }
    }

    private static int garantirLivro(Connection conexao, String titulo, String autor) throws SQLException {
        try (PreparedStatement consulta = conexao.prepareStatement(
                "SELECT id FROM livros WHERE titulo = ? AND autor = ? ORDER BY id FETCH FIRST ROW ONLY")) {
            consulta.setString(1, titulo);
            consulta.setString(2, autor);
            try (ResultSet resultado = consulta.executeQuery()) {
                if (resultado.next()) {
                    return resultado.getInt("id");
                }
            }
        }
        try (PreparedStatement statement = conexao.prepareStatement(
                "INSERT INTO livros (titulo, autor) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, titulo);
            statement.setString(2, autor);
            statement.executeUpdate();
            return idGerado(statement);
        }
    }

    private static List<Integer> criarExemplares(Connection conexao, int livroId, int quantidade)
            throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "INSERT INTO exemplares (livro_id, status) VALUES (?, 'DISPONIVEL')";
        try (PreparedStatement statement = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < quantidade; i++) {
                statement.setInt(1, livroId);
                statement.executeUpdate();
                ids.add(idGerado(statement));
            }
        }
        return ids;
    }

    private static void emprestarExemplar(Connection conexao, int exemplarId, int alunoId, LocalDate vencimento,
                                          int renovacoes, LocalDate devolucao, double multa) throws SQLException {
        String sql = "INSERT INTO emprestimos (exemplar_id, usuario_id, data_limite_devolver, data_devolucao, "
                + "multa, renovacoes) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = conexao.prepareStatement(sql)) {
            statement.setInt(1, exemplarId);
            statement.setInt(2, alunoId);
            statement.setDate(3, Date.valueOf(vencimento));
            statement.setDate(4, devolucao == null ? null : Date.valueOf(devolucao));
            statement.setDouble(5, multa);
            statement.setInt(6, renovacoes);
            statement.executeUpdate();
        }
        if (devolucao == null) {
            atualizarStatus(conexao, exemplarId, "EMPRESTADO");
        }
    }

    private static void criarReserva(Connection conexao, int exemplarId, int alunoId) throws SQLException {
        try (PreparedStatement statement = conexao.prepareStatement(
                "INSERT INTO reservas (exemplar_id, usuario_id, ativa, data_reserva) VALUES (?, ?, TRUE, CURRENT_DATE)")) {
            statement.setInt(1, exemplarId);
            statement.setInt(2, alunoId);
            statement.executeUpdate();
        }
    }

    private static void atualizarStatus(Connection conexao, int exemplarId, String status) throws SQLException {
        try (PreparedStatement statement = conexao.prepareStatement("UPDATE exemplares SET status = ? WHERE id = ?")) {
            statement.setString(1, status);
            statement.setInt(2, exemplarId);
            statement.executeUpdate();
        }
    }

    private static int idGerado(PreparedStatement statement) throws SQLException {
        try (ResultSet chaves = statement.getGeneratedKeys()) {
            if (!chaves.next()) {
                throw new SQLException("O banco não retornou o identificador gerado.");
            }
            return chaves.getInt(1);
        }
    }
}