package edu.cjlu.library.persistence;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class DerbyDatabase {
    private final String jdbcUrl;

    public DerbyDatabase(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
    }

    public void initialize() throws SQLException {
        transaction(connection -> {
            createIfMissing(connection, "BOOKS", """
                    CREATE TABLE BOOKS (
                        ID VARCHAR(32) NOT NULL PRIMARY KEY,
                        TITLE VARCHAR(160) NOT NULL,
                        AUTHOR VARCHAR(120) NOT NULL,
                        TOTAL_COPIES INTEGER NOT NULL CHECK (TOTAL_COPIES > 0),
                        AVAILABLE_COPIES INTEGER NOT NULL,
                        CONSTRAINT VALID_STOCK CHECK (AVAILABLE_COPIES BETWEEN 0 AND TOTAL_COPIES)
                    )
                    """);
            createIfMissing(connection, "MEMBERS", """
                    CREATE TABLE MEMBERS (
                        ID VARCHAR(32) NOT NULL PRIMARY KEY,
                        NAME VARCHAR(100) NOT NULL
                    )
                    """);
            createIfMissing(connection, "LOANS", """
                    CREATE TABLE LOANS (
                        ID VARCHAR(36) NOT NULL PRIMARY KEY,
                        MEMBER_ID VARCHAR(32) NOT NULL REFERENCES MEMBERS(ID),
                        BOOK_ID VARCHAR(32) NOT NULL REFERENCES BOOKS(ID),
                        BORROWED_ON DATE NOT NULL,
                        RETURNED_ON DATE,
                        CONSTRAINT VALID_RETURN_DATE CHECK (RETURNED_ON >= BORROWED_ON)
                    )
                    """);
            return null;
        });
    }

    private void createIfMissing(Connection connection, String table, String sql) throws SQLException {
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet tables = metadata.getTables(null, connection.getSchema(), table, new String[]{"TABLE"})) {
            if (tables.next()) {
                return;
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        } catch (SQLException exception) {
            if (!"X0Y32".equals(exception.getSQLState())) {
                throw exception;
            }
        }
    }

    public <T> T query(SqlWork<T> work) throws SQLException {
        try (Connection connection = DriverManager.getConnection(jdbcUrl)) {
            return work.execute(connection);
        }
    }

    public <T> T transaction(SqlWork<T> work) throws SQLException {
        return query(connection -> {
            connection.setAutoCommit(false);
            try {
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException | Error exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    exception.addSuppressed(rollbackFailure);
                }
                throw exception;
            }
        });
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }
}
