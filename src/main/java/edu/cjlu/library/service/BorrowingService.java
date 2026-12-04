package edu.cjlu.library.service;

import edu.cjlu.library.domain.BorrowingRecord;
import edu.cjlu.library.persistence.BookDao;
import edu.cjlu.library.persistence.DerbyDatabase;
import edu.cjlu.library.persistence.LoanDao;
import edu.cjlu.library.persistence.MemberDao;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class BorrowingService {
    private final DerbyDatabase database;
    private final BookDao books;
    private final MemberDao members;
    private final LoanDao loans;
    private final Clock clock;

    public BorrowingService(DerbyDatabase database, BookDao books, MemberDao members, LoanDao loans, Clock clock) {
        this.database = database;
        this.books = books;
        this.members = members;
        this.loans = loans;
        this.clock = clock;
    }

    public String borrow(String memberId, String bookId) throws SQLException {
        String member = Input.id(memberId, "Member ID");
        String book = Input.id(bookId, "Book ID");
        String recordId = UUID.randomUUID().toString().toUpperCase(Locale.ROOT);
        return database.transaction(connection -> {
            if (!members.exists(connection, member)) {
                throw new LibraryException("Member " + member + " is not registered.");
            }
            if (!books.borrowCopy(connection, book)) {
                if (books.find(connection, book).isEmpty()) {
                    throw new LibraryException("Book " + book + " was not found.");
                }
                throw new LibraryException("No copies of " + book + " are available.");
            }
            loans.insert(connection, recordId, member, book, LocalDate.now(clock));
            return recordId;
        });
    }

    public void returnBook(String recordId) throws SQLException {
        String id = Input.required(recordId, "Loan record ID", 36).toUpperCase(Locale.ROOT);
        database.transaction(connection -> {
            BorrowingRecord record = loans.find(connection, id)
                    .orElseThrow(() -> new LibraryException("Loan record " + id + " was not found."));
            if (!record.isActive() || !loans.markReturned(connection, id, LocalDate.now(clock))) {
                throw new LibraryException("This loan has already been returned.");
            }
            if (!books.restoreCopy(connection, record.bookId())) {
                throw new IllegalStateException("Cannot restore a copy for book " + record.bookId());
            }
            return null;
        });
    }

    public List<BorrowingRecord> records(boolean activeOnly) throws SQLException {
        return database.query(connection -> loans.list(connection, activeOnly));
    }
}
