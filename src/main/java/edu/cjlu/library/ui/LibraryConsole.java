package edu.cjlu.library.ui;

import edu.cjlu.library.domain.Book;
import edu.cjlu.library.domain.BorrowingRecord;
import edu.cjlu.library.domain.LibraryUser;
import edu.cjlu.library.service.BookService;
import edu.cjlu.library.service.BorrowingService;
import edu.cjlu.library.service.LibraryException;
import edu.cjlu.library.service.MemberService;
import java.io.PrintStream;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public final class LibraryConsole {
    private final Scanner input;
    private final PrintStream output;
    private final BookService books;
    private final MemberService members;
    private final BorrowingService loans;

    public LibraryConsole(Scanner input, PrintStream output, BookService books, MemberService members,
                          BorrowingService loans) {
        this.input = input;
        this.output = output;
        this.books = books;
        this.members = members;
        this.loans = loans;
    }

    public void run() {
        try {
            while (true) {
                output.println("""
                        1 Add book    2 Update book    3 Search books    4 Register member
                        5 Borrow book 6 Return book    7 Borrowing records
                        8 List books  9 List members   0 Exit
                        """);
                String action = read("Select");
                if ("0".equals(action)) {
                    break;
                }
                try {
                    execute(action);
                } catch (NumberFormatException exception) {
                    output.println("Enter a whole number for the number of copies.");
                } catch (LibraryException exception) {
                    output.println("Operation failed: " + exception.getMessage());
                } catch (SQLException exception) {
                    output.println("Could not complete the database operation (" + exception.getSQLState() + ").");
                }
            }
        } catch (NoSuchElementException ignored) {
            // End of input or q at any prompt leaves the console.
        }
        output.println("Library closed.");
    }

    private void execute(String action) throws SQLException {
        switch (action) {
            case "1" -> {
                books.add(read("Book ID"), read("Title"), read("Author"), Integer.parseInt(read("Copies")));
                output.println("Book added.");
            }
            case "2" -> {
                books.update(read("Book ID"), read("New title"), read("New author"));
                output.println("Book updated.");
            }
            case "3" -> printBooks(books.search(read("Book ID or title")), "No matching books.");
            case "4" -> {
                members.register(read("Member ID"), read("Name"));
                output.println("Member registered.");
            }
            case "5" -> output.println("Book borrowed. Record ID: " + loans.borrow(read("Member ID"), read("Book ID")));
            case "6" -> {
                loans.returnBook(read("Loan record ID"));
                output.println("Book returned.");
            }
            case "7" -> {
                List<BorrowingRecord> records = loans.records(false);
                if (records.isEmpty()) {
                    output.println("No borrowing records.");
                } else {
                    records.forEach(this::printLoan);
                }
            }
            case "8" -> printBooks(books.search(""), "No books in the catalogue.");
            case "9" -> members.list().stream().map(LibraryUser::getSummary).forEach(output::println);
            default -> output.println("Enter a number between 0 and 9.");
        }
    }

    private String read(String prompt) {
        output.print(prompt + " (q to quit): ");
        String value = input.nextLine().strip();
        if ("q".equalsIgnoreCase(value)) {
            throw new NoSuchElementException();
        }
        return value;
    }

    private void printBooks(List<Book> results, String emptyMessage) {
        if (results.isEmpty()) {
            output.println(emptyMessage);
            return;
        }
        for (Book book : results) {
            output.printf("%s | %s | %s | available %d/%d%n", book.id(), book.title(), book.author(),
                    book.availableCopies(), book.totalCopies());
        }
    }

    private void printLoan(BorrowingRecord loan) {
        output.printf("%s | member=%s | book=%s | borrowed=%s | status=%s%n", loan.id(), loan.memberId(),
                loan.bookId(), loan.borrowedOn(), loan.isActive() ? "Active" : "Returned " + loan.returnedOn());
    }
}
