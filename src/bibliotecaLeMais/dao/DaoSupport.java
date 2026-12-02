package bibliotecaLeMais.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

final class DaoSupport {
    private DaoSupport() {
    }

    static int idGerado(PreparedStatement statement) throws SQLException {
        try (ResultSet chaves = statement.getGeneratedKeys()) {
            if (!chaves.next()) {
                throw new SQLException("O banco não retornou o identificador gerado.");
            }
            return chaves.getInt(1);
        }
    }

    static IllegalStateException erro(String operacao, SQLException causa) {
        return new IllegalStateException("Falha ao " + operacao + ": " + causa.getMessage(), causa);
    }
}