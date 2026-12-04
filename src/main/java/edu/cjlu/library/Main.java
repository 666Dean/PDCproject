package edu.cjlu.library;

import edu.cjlu.library.persistence.BookDao;
import edu.cjlu.library.persistence.DerbyDatabase;
import edu.cjlu.library.persistence.LoanDao;
import edu.cjlu.library.persistence.MemberDao;
import edu.cjlu.library.service.BookService;
import edu.cjlu.library.service.BorrowingService;
import edu.cjlu.library.service.MemberService;
import edu.cjlu.library.ui.LibraryConsole;
import edu.cjlu.library.ui.LibraryFrame;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Scanner;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        boolean console = args.length == 1 && "--console".equals(args[0]);
        if (args.length > 0 && !console) {
            System.out.println("Usage: java -jar library-management-2.0.0.jar [--console]");
            return;
        }
        try {
            Path data = Path.of(System.getProperty("library.data.dir", "data")).toAbsolutePath().normalize();
            Files.createDirectories(data);
            if (System.getProperty("derby.stream.error.file") == null) {
                System.setProperty("derby.stream.error.file", data.resolve("derby.log").toString());
            }
            DerbyDatabase database = new DerbyDatabase("jdbc:derby:" + data.resolve("library-db") + ";create=true");
            database.initialize();

            BookDao bookDao = new BookDao();
            MemberDao memberDao = new MemberDao();
            BookService books = new BookService(database, bookDao);
            MemberService members = new MemberService(database, memberDao);
            BorrowingService loans = new BorrowingService(database, bookDao, memberDao, new LoanDao(), Clock.systemDefaultZone());
            if (console) {
                new LibraryConsole(new Scanner(System.in), System.out, books, members, loans).run();
                return;
            }
            SwingUtilities.invokeLater(() -> {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ignored) {
                    // The cross-platform Swing look and feel is also supported.
                }
                new LibraryFrame(books, members, loans).setVisible(true);
            });
        } catch (Exception exception) {
            exception.printStackTrace(System.err);
            if (!console && !java.awt.GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(null, "Could not open the library database. See the console for details. "
                        + "If the library is already open, close the other instance and try again.",
                        "Library startup failed", JOptionPane.ERROR_MESSAGE);
            }
            System.exit(1);
        }
    }
}
