package edu.cjlu.library.persistence;

import edu.cjlu.library.domain.BorrowingRecord;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class LoanDao {
    private static final String SELECT_RECORDS = """
            SELECT L.ID, L.MEMBER_ID, M.NAME, L.BOOK_ID, B.TITLE, L.BORROWED_ON, L.RETURNED_ON
            FROM LOANS L JOIN MEMBERS M ON M.ID = L.MEMBER_ID JOIN BOOKS B ON B.ID = L.BOOK_ID
            """;

    public void insert(Connection connection, String id, String memberId, String bookId, LocalDate date)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO LOANS (ID, MEMBER_ID, BOOK_ID, BORROWED_ON) VALUES (?, ?, ?, ?)
                """)) {
            statement.setString(1, id);
            statement.setString(2, memberId);
            statement.setString(3, bookId);
            statement.setDate(4, Date.valueOf(date));
            statement.executeUpdate();
        }
    }

    public Optional<BorrowingRecord> find(Connection connection, String id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_RECORDS + "WHERE L.ID = ?")) {
            statement.setString(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(read(rows)) : Optional.empty();
            }
        }
    }

    public boolean markReturned(Connection connection, String id, LocalDate date) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE LOANS SET RETURNED_ON = ? WHERE ID = ? AND RETURNED_ON IS NULL
                """)) {
            statement.setDate(1, Date.valueOf(date));
            statement.setString(2, id);
            return statement.executeUpdate() == 1;
        }
    }

    public List<BorrowingRecord> list(Connection connection, boolean activeOnly) throws SQLException {
        String filter = activeOnly ? "WHERE L.RETURNED_ON IS NULL " : "";
        try (PreparedStatement statement = connection.prepareStatement(
                SELECT_RECORDS + filter + "ORDER BY L.BORROWED_ON DESC, L.ID");
             ResultSet rows = statement.executeQuery()) {
            List<BorrowingRecord> records = new ArrayList<>();
            while (rows.next()) {
                records.add(read(rows));
            }
            return records;
        }
    }

    private BorrowingRecord read(ResultSet row) throws SQLException {
        Date returned = row.getDate("RETURNED_ON");
        return new BorrowingRecord(row.getString("ID"), row.getString("MEMBER_ID"), row.getString("NAME"),
                row.getString("BOOK_ID"), row.getString("TITLE"), row.getDate("BORROWED_ON").toLocalDate(),
                returned == null ? null : returned.toLocalDate());
    }
}
