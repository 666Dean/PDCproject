package edu.cjlu.library.service;

import edu.cjlu.library.domain.Book;
import edu.cjlu.library.persistence.BookDao;
import edu.cjlu.library.persistence.DerbyDatabase;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

public final class BookService {
    private final DerbyDatabase database;
    private final BookDao books;

    public BookService(DerbyDatabase database, BookDao books) {
        this.database = database;
        this.books = books;
    }

    public void add(String id, String title, String author, int copies) throws SQLException {
        Book book = new Book(Input.id(id, "Book ID"), Input.required(title, "Title", 160),
                Input.required(author, "Author", 120), copies, copies);
        if (copies < 1) {
            throw new LibraryException("Enter at least one copy.");
        }
        try {
            database.query(connection -> {
                books.insert(connection, book);
                return null;
            });
        } catch (SQLException exception) {
            if ("23505".equals(exception.getSQLState())) {
                throw new LibraryException("Book ID " + book.id() + " already exists.");
            }
            throw exception;
        }
    }

    public void update(String id, String title, String author) throws SQLException {
        String bookId = Input.id(id, "Book ID");
        String newTitle = Input.required(title, "Title", 160);
        String newAuthor = Input.required(author, "Author", 120);
        boolean updated = database.query(connection -> books.updateDetails(connection, bookId, newTitle, newAuthor));
        if (!updated) {
            throw new LibraryException("Book " + bookId + " was not found.");
        }
    }

    public List<Book> search(String keyword) throws SQLException {
        String query = keyword == null ? "" : keyword.strip().toLowerCase(Locale.ROOT);
        return database.query(connection -> books.search(connection, query));
    }
}
