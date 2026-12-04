package edu.cjlu.library.persistence;

import edu.cjlu.library.domain.Book;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class BookDao {
    public void insert(Connection connection, Book book) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO BOOKS (ID, TITLE, AUTHOR, TOTAL_COPIES, AVAILABLE_COPIES)
                VALUES (?, ?, ?, ?, ?)
                """)) {
            statement.setString(1, book.id());
            statement.setString(2, book.title());
            statement.setString(3, book.author());
            statement.setInt(4, book.totalCopies());
            statement.setInt(5, book.availableCopies());
            statement.executeUpdate();
        }
    }

    public boolean updateDetails(Connection connection, String id, String title, String author) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE BOOKS SET TITLE = ?, AUTHOR = ? WHERE ID = ?")) {
            statement.setString(1, title);
            statement.setString(2, author);
            statement.setString(3, id);
            return statement.executeUpdate() == 1;
        }
    }

    public List<Book> search(Connection connection, String keyword) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT ID, TITLE, AUTHOR, TOTAL_COPIES, AVAILABLE_COPIES
                FROM BOOKS WHERE LOWER(ID) LIKE ? ESCAPE '!' OR LOWER(TITLE) LIKE ? ESCAPE '!' ORDER BY ID
                """)) {
            String literal = keyword.replace("!", "!!").replace("%", "!%").replace("_", "!_");
            String pattern = "%" + literal + "%";
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            try (ResultSet rows = statement.executeQuery()) {
                List<Book> books = new ArrayList<>();
                while (rows.next()) {
                    books.add(read(rows));
                }
                return books;
            }
        }
    }

    public Optional<Book> find(Connection connection, String id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT ID, TITLE, AUTHOR, TOTAL_COPIES, AVAILABLE_COPIES FROM BOOKS WHERE ID = ?
                """)) {
            statement.setString(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(read(rows)) : Optional.empty();
            }
        }
    }

    public boolean borrowCopy(Connection connection, String id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE BOOKS SET AVAILABLE_COPIES = AVAILABLE_COPIES - 1
                WHERE ID = ? AND AVAILABLE_COPIES > 0
                """)) {
            statement.setString(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean restoreCopy(Connection connection, String id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE BOOKS SET AVAILABLE_COPIES = AVAILABLE_COPIES + 1
                WHERE ID = ? AND AVAILABLE_COPIES < TOTAL_COPIES
                """)) {
            statement.setString(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private Book read(ResultSet row) throws SQLException {
        return new Book(row.getString("ID"), row.getString("TITLE"), row.getString("AUTHOR"),
                row.getInt("TOTAL_COPIES"), row.getInt("AVAILABLE_COPIES"));
    }
}
