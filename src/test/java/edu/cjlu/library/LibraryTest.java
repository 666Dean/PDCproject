package edu.cjlu.library;

import edu.cjlu.library.domain.Book;
import edu.cjlu.library.domain.BorrowingRecord;
import edu.cjlu.library.persistence.BookDao;
import edu.cjlu.library.persistence.DerbyDatabase;
import edu.cjlu.library.persistence.LoanDao;
import edu.cjlu.library.persistence.MemberDao;
import edu.cjlu.library.service.BookService;
import edu.cjlu.library.service.BorrowingService;
import edu.cjlu.library.service.LibraryException;
import edu.cjlu.library.service.MemberService;
import edu.cjlu.library.ui.LibraryConsole;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class LibraryTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T09:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.now(CLOCK);
    @Rule public final TemporaryFolder folder = new TemporaryFolder();
    private String memoryUrl;
    private DerbyDatabase database;
    private BookService books;
    private MemberService members;
    private BorrowingService loans;

    @Before
    public void openDatabase() throws SQLException {
        memoryUrl = "jdbc:derby:memory:library-" + UUID.randomUUID();
        configure(memoryUrl);
    }

    @After
    public void dropDatabase() throws SQLException {
        shutdown(memoryUrl + ";drop=true", "08006");
    }

    private void configure(String url) throws SQLException {
        database = new DerbyDatabase(url + ";create=true");
        database.initialize();
        BookDao bookDao = new BookDao();
        MemberDao memberDao = new MemberDao();
        books = new BookService(database, bookDao);
        members = new MemberService(database, memberDao);
        loans = new BorrowingService(database, bookDao, memberDao, new LoanDao(), CLOCK);
    }

    private void shutdown(String url, String expectedState) throws SQLException {
        try {
            DriverManager.getConnection(url);
            fail("Derby should signal successful shutdown with a SQLState");
        } catch (SQLException exception) {
            if (!expectedState.equals(exception.getSQLState())) {
                throw exception;
            }
        }
    }

    @Test
    public void updatedBookCanBeFoundByIdAndTitle() throws SQLException {
        books.add(" b100 ", "Clean Code", "Robert Martin", 2);
        books.update("b100", "Clean Code Handbook", "Robert C. Martin");
        List<Book> expected = List.of(new Book("B100", "Clean Code Handbook", "Robert C. Martin", 2, 2));
        assertEquals(expected, books.search("handBOOK"));
        assertEquals(expected, books.search("b100"));
        assertTrue(books.search("unknown").isEmpty());
    }

    @Test
    public void duplicateMemberIdsDoNotOverwriteARegistration() throws SQLException {
        members.register("m1", "Alex Chen");
        LibraryException error = assertThrows(LibraryException.class, () -> members.register(" M1 ", "Another member"));
        assertTrue(error.getMessage().contains("already registered"));
        assertEquals(1, members.list().size());
        assertEquals("Alex Chen", members.list().get(0).name());
    }

    @Test
    public void zeroCopiesAreRejected() throws SQLException {
        assertThrows(LibraryException.class, () -> books.add("B100", "Clean Code", "Robert Martin", 0));
        assertTrue(books.search("").isEmpty());
    }

    @Test
    public void lastCopyCanBeBorrowedOnlyOnce() throws SQLException {
        stockOne();
        String record = loans.borrow("M1", "B100");
        LibraryException error = assertThrows(LibraryException.class, () -> loans.borrow("M1", "B100"));
        assertTrue(error.getMessage().contains("No copies"));
        assertEquals(0, books.search("B100").get(0).availableCopies());
        assertEquals(List.of(record), loans.records(true).stream().map(BorrowingRecord::id).toList());
    }

    @Test
    public void unregisteredBorrowerLeavesStockAndHistoryUnchanged() throws SQLException {
        stockOne();
        LibraryException error = assertThrows(LibraryException.class, () -> loans.borrow("M2", "B100"));
        assertTrue(error.getMessage().contains("not registered"));
        assertEquals(1, books.search("B100").get(0).availableCopies());
        assertTrue(loans.records(false).isEmpty());
    }

    @Test
    public void missingBookProducesClearErrorAndNoLoan() throws SQLException {
        stockOne();
        LibraryException error = assertThrows(LibraryException.class, () -> loans.borrow("M1", "B404"));
        assertTrue(error.getMessage().contains("was not found"));
        assertTrue(loans.records(false).isEmpty());
    }

    @Test
    public void returnRestoresStockAndKeepsCompletedHistory() throws SQLException {
        stockOne();
        String id = loans.borrow("M1", "B100");
        loans.returnBook(id);
        assertTrue(loans.records(true).isEmpty());
        BorrowingRecord closed = loans.records(false).get(0);
        assertEquals(id, closed.id());
        assertEquals(TODAY, closed.returnedOn());
        assertFalse(closed.isActive());
        assertEquals(1, books.search("B100").get(0).availableCopies());
        assertThrows(LibraryException.class, () -> loans.returnBook(id));
        assertEquals(1, books.search("B100").get(0).availableCopies());
    }

    @Test
    public void fileDatabaseKeepsCatalogueMembersAndLoansAfterClose() throws Exception {
        Path dbPath = folder.newFolder().toPath().resolve("library-db");
        String diskUrl = "jdbc:derby:" + dbPath;
        configure(diskUrl);
        try {
            stockOne();
            String id = loans.borrow("M1", "B100");
            shutdown(diskUrl + ";shutdown=true", "08006");
            configure(diskUrl);
            assertEquals(0, books.search("B100").get(0).availableCopies());
            assertEquals("Alex Chen", members.list().get(0).name());
            assertEquals(id, loans.records(true).get(0).id());
        } finally {
            shutdown(diskUrl + ";shutdown=true", "08006");
        }
    }

    @Test
    public void failingLoanInsertRollsBackTheStockChange() throws SQLException {
        stockOne();
        database.query(connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("ALTER TABLE LOANS ADD CONSTRAINT BLOCK_TEST_LOAN CHECK (MEMBER_ID <> 'M1')");
            }
            return null;
        });
        SQLException error = assertThrows(SQLException.class, () -> loans.borrow("M1", "B100"));
        assertEquals("23513", error.getSQLState());
        assertEquals(1, books.search("B100").get(0).availableCopies());
        assertTrue(loans.records(false).isEmpty());
    }

    @Test
    public void racingBorrowersCannotBothTakeTheLastCopy() throws Exception {
        stockOne();
        members.register("M2", "Taylor Wang");
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = workers.submit(() -> tryBorrow(start, "M1"));
            Future<Boolean> second = workers.submit(() -> tryBorrow(start, "M2"));
            start.countDown();
            assertNotEquals(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
        } finally {
            workers.shutdownNow();
        }
        assertEquals(1, loans.records(true).size());
        assertEquals(0, books.search("B100").get(0).availableCopies());
    }

    @Test
    public void catalogueTreatsPercentAndUnderscoreAsLiteralCharacters() throws SQLException {
        books.add("B100", "Java 100% Practice!", "Alex Ray", 1);
        books.add("B200", "Java Practice", "Taylor Wu", 1);
        books.add("B_300", "Data Models", "Chris Hu", 1);
        assertEquals(List.of("B100"), books.search("%").stream().map(Book::id).toList());
        assertEquals(List.of("B_300"), books.search("_").stream().map(Book::id).toList());
        assertEquals(List.of("B100"), books.search("!").stream().map(Book::id).toList());
    }

    @Test
    public void consoleReportsEmptyResultsAndAcceptsTheNextOperation() throws SQLException {
        books.add("B100", "Clean Code", "Robert Martin", 1);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (Scanner input = new Scanner("3\nMissing title\n7\n4\nM1\nAlex Chen\n9\n0\n");
             PrintStream display = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            new LibraryConsole(input, display, books, members, loans).run();
        }
        String transcript = output.toString(StandardCharsets.UTF_8);
        assertTrue(transcript.contains("No matching books."));
        assertTrue(transcript.contains("No borrowing records."));
        assertTrue(transcript.contains("Member registered."));
        assertTrue(transcript.contains("Member M1  ·  Alex Chen"));
        assertEquals("M1", members.list().get(0).id());
    }

    private boolean tryBorrow(CountDownLatch start, String member) throws Exception {
        start.await();
        try {
            loans.borrow(member, "B100");
            return true;
        } catch (LibraryException exception) {
            assertTrue(exception.getMessage().contains("No copies"));
            return false;
        }
    }

    private void stockOne() throws SQLException {
        books.add("B100", "Clean Code", "Robert Martin", 1);
        members.register("M1", "Alex Chen");
    }
}
