package edu.cjlu.library.ui;

import edu.cjlu.library.domain.Book;
import edu.cjlu.library.domain.BorrowingRecord;
import edu.cjlu.library.domain.Member;
import edu.cjlu.library.service.BookService;
import edu.cjlu.library.service.BorrowingService;
import edu.cjlu.library.service.LibraryException;
import edu.cjlu.library.service.MemberService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;

public final class LibraryFrame extends JFrame {
    private static final Color NAVY = new Color(20, 39, 61);
    private static final Color INK = new Color(28, 47, 68);
    private static final Color MUTED = new Color(69, 87, 105);
    private static final Color LINE = new Color(215, 224, 233);
    private static final Color ERROR = new Color(155, 34, 42);
    private final BookService books;
    private final MemberService members;
    private final BorrowingService loans;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel status = new JLabel(" ");
    private final JTextField keyword = new JTextField(27);
    private final JCheckBox activeOnly = new JCheckBox("Active loans only");
    private final JButton roleSwitch = new JButton("Open reader view");
    private final JButton edit = new JButton("Edit selected book");
    private final JButton borrow = new JButton("Borrow selected book");
    private final JButton returnLoan = new JButton("Return selected loan");
    private final JPanel catalogActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

    private final Rows<Book> bookRows = new Rows<>(List.of(
            new Rows.Column<>("Book ID", String.class, Book::id),
            new Rows.Column<>("Title", String.class, Book::title),
            new Rows.Column<>("Author", String.class, Book::author),
            new Rows.Column<>("Available", Integer.class, Book::availableCopies),
            new Rows.Column<>("Total", Integer.class, Book::totalCopies)));
    private final Rows<Member> memberRows = new Rows<>(List.of(
            new Rows.Column<>("Member ID", String.class, Member::id),
            new Rows.Column<>("Name", String.class, Member::name)));
    private final Rows<BorrowingRecord> loanRows = new Rows<>(List.of(
            new Rows.Column<>("Loan ID", String.class, BorrowingRecord::id),
            new Rows.Column<>("Member", String.class, loan -> loan.memberId() + " · " + loan.memberName()),
            new Rows.Column<>("Book", String.class, loan -> loan.bookId() + " · " + loan.bookTitle()),
            new Rows.Column<>("Borrowed", String.class, loan -> loan.borrowedOn().toString()),
            new Rows.Column<>("Returned", String.class, loan -> loan.isActive() ? "" : loan.returnedOn().toString()),
            new Rows.Column<>("Status", String.class, loan -> loan.isActive() ? "Active" : "Returned")));
    private final JTable catalog = table(bookRows, "Catalogue books", 95, 370, 225, 85, 70);
    private final JTable memberTable = table(memberRows, "Registered members", 160, 620);
    private final JTable loanTable = table(loanRows, "Loan history", 270, 155, 220, 91, 91, 75);
    private final JPanel memberPage;
    private final JPanel loanPage;
    private boolean readerView;

    public LibraryFrame(BookService books, MemberService members, BorrowingService loans) {
        super("Library Management System");
        this.books = books;
        this.members = members;
        this.loans = loans;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(850, 560));
        setSize(1080, 690);
        setLocationRelativeTo(null);
        add(header(), BorderLayout.NORTH);

        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setBackground(new Color(244, 247, 250));
        workspace.setBorder(BorderFactory.createEmptyBorder(18, 22, 15, 22));
        tabs.addTab("Catalogue", cataloguePage());
        memberPage = membersPage();
        loanPage = loansPage();
        tabs.addTab("Members", memberPage);
        tabs.addTab("Loan history", loanPage);
        tabs.addChangeListener(event -> refresh());
        workspace.add(tabs, BorderLayout.CENTER);
        add(workspace, BorderLayout.CENTER);

        status.setForeground(MUTED);
        status.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
                BorderFactory.createEmptyBorder(9, 23, 9, 23)));
        add(status, BorderLayout.SOUTH);
        updateActions();
        refresh();
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        JLabel title = new JLabel("Library Management System");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        title.setForeground(Color.WHITE);
        roleSwitch.addActionListener(event -> switchView());
        header.add(title, BorderLayout.CENTER);
        header.add(roleSwitch, BorderLayout.EAST);
        return header;
    }

    private JPanel cataloguePage() {
        JLabel searchLabel = new JLabel("Book ID or title");
        searchLabel.setLabelFor(keyword);
        JButton search = new JButton("Search");
        search.addActionListener(event -> refresh());
        keyword.addActionListener(event -> refresh());
        JButton clear = new JButton("Clear");
        clear.addActionListener(event -> {
            keyword.setText("");
            refresh();
            keyword.requestFocusInWindow();
        });
        JButton add = new JButton("Add book");
        add.addActionListener(event -> editBook(null));
        edit.addActionListener(event -> selectedBookOrEdit());
        borrow.addActionListener(event -> run(this::borrowSelected));
        catalogActions.add(add);
        catalogActions.add(edit);
        catalogActions.add(borrow);
        catalog.getSelectionModel().addListSelectionListener(event -> updateActions());
        JPanel searchControls = toolbar(searchLabel, keyword, search, clear);
        JPanel controls = new JPanel(new BorderLayout(0, 8));
        controls.setOpaque(false);
        controls.add(searchControls, BorderLayout.NORTH);
        controls.add(catalogActions, BorderLayout.SOUTH);
        return page("Catalogue", controls, catalog);
    }

    private void selectedBookOrEdit() {
        Book selected = selected(catalog, bookRows);
        if (selected != null) {
            editBook(selected);
        }
    }

    private JPanel membersPage() {
        JButton register = new JButton("Register member");
        register.addActionListener(event -> {
            JTextField id = new JTextField(22);
            JTextField name = new JTextField(22);
            form("Register member", "Register", List.of(new Field("Member ID", id), new Field("Full name", name)),
                    () -> members.register(id.getText(), name.getText()), () -> refreshMembers("Member registered."));
        });
        return page("Members", toolbar(register), memberTable);
    }

    private JPanel loansPage() {
        activeOnly.addActionListener(event -> refresh());
        returnLoan.addActionListener(event -> run(this::returnSelected));
        loanTable.getSelectionModel().addListSelectionListener(event -> updateActions());
        return page("Loan history", toolbar(activeOnly, returnLoan), loanTable);
    }

    private JPanel page(String name, JPanel controls, JTable table) {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 17, 16, 17));
        JLabel label = new JLabel(name);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 21f));
        label.setForeground(INK);
        JPanel heading = new JPanel(new BorderLayout(0, 10));
        heading.setOpaque(false);
        heading.add(label, BorderLayout.NORTH);
        heading.add(controls, BorderLayout.CENTER);
        panel.add(heading, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(LINE));
        scroll.getViewport().setBackground(Color.WHITE);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel toolbar(JComponent... controls) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        for (JComponent control : controls) {
            bar.add(control);
        }
        return bar;
    }

    private void switchView() {
        readerView = !readerView;
        if (readerView) {
            tabs.setSelectedIndex(0);
            tabs.remove(memberPage);
            tabs.remove(loanPage);
            roleSwitch.setText("Open staff workspace");
        } else {
            tabs.addTab("Members", memberPage);
            tabs.addTab("Loan history", loanPage);
            roleSwitch.setText("Open reader view");
        }
        catalogActions.setVisible(!readerView);
        updateActions();
        refresh();
    }

    private void refresh() {
        run(() -> {
            switch (tabs.getSelectedIndex()) {
                case 0 -> refreshCatalogue("");
                case 1 -> refreshMembers("");
                case 2 -> refreshLoans("");
                default -> { }
            }
        });
    }

    private void refreshCatalogue(String message) throws SQLException {
        List<Book> matches = books.search(keyword.getText());
        bookRows.replace(matches);
        String count = matches.size() + (matches.size() == 1 ? " title" : " titles");
        showStatus(message.isBlank() ? count : message + "  ·  " + count, false);
        updateActions();
    }

    private void refreshMembers(String message) throws SQLException {
        List<Member> results = members.list();
        memberRows.replace(results);
        showStatus(message.isBlank() ? results.size() + " registered" : message, false);
    }

    private void refreshLoans(String message) throws SQLException {
        List<BorrowingRecord> results = loans.records(activeOnly.isSelected());
        loanRows.replace(results);
        showStatus(message.isBlank() ? results.size() + " records" : message, false);
        updateActions();
    }

    private void editBook(Book current) {
        boolean adding = current == null;
        JTextField id = new JTextField(adding ? "" : current.id(), 26);
        id.setEditable(adding);
        JTextField title = new JTextField(adding ? "" : current.title(), 26);
        JTextField author = new JTextField(adding ? "" : current.author(), 26);
        JTextField copies = new JTextField("1", 10);
        List<Field> fields = adding
                ? List.of(new Field("Book ID", id), new Field("Title", title), new Field("Author", author), new Field("Copies", copies))
                : List.of(new Field("Book ID", id), new Field("Title", title), new Field("Author", author));
        form(adding ? "Add book" : "Edit book", "Save book", fields, () -> {
            if (adding) {
                int count;
                try {
                    count = Integer.parseInt(copies.getText().strip());
                } catch (NumberFormatException exception) {
                    throw new LibraryException("Enter a whole number for the number of copies.");
                }
                books.add(id.getText(), title.getText(), author.getText(), count);
            } else {
                books.update(current.id(), title.getText(), author.getText());
            }
        }, () -> {
            keyword.setText("");
            refreshCatalogue(adding ? "Book added." : "Book updated.");
        });
    }

    private void borrowSelected() throws SQLException {
        Book book = selected(catalog, bookRows);
        if (book == null || book.availableCopies() == 0) {
            return;
        }
        List<Member> choices = members.list();
        if (choices.isEmpty()) {
            showStatus("Register a member before borrowing a book.", true);
            tabs.setSelectedComponent(memberPage);
            showStatus("Register a member before borrowing a book.", true);
            return;
        }
        JComboBox<Member> member = new JComboBox<>(choices.toArray(Member[]::new));
        member.setSelectedIndex(-1);
        form("Borrow book", "Confirm loan", List.of(
                new Field("Selected book", new JLabel(book.id() + " · " + book.title())), new Field("Member", member)),
                () -> {
                    Member borrower = (Member) member.getSelectedItem();
                    if (borrower == null) {
                        throw new LibraryException("Select a registered member.");
                    }
                    loans.borrow(borrower.id(), book.id());
                }, () -> refreshCatalogue("Book borrowed. See Loan history for its record."));
    }

    private void returnSelected() throws SQLException {
        BorrowingRecord loan = selected(loanTable, loanRows);
        if (loan == null || !loan.isActive()) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Return " + loan.bookTitle() + " borrowed by " + loan.memberName() + "?",
                "Return loan", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice == JOptionPane.OK_OPTION) {
            loans.returnBook(loan.id());
            refreshLoans("Book returned and availability restored.");
        }
    }

    private void updateActions() {
        Book book = selected(catalog, bookRows);
        edit.setEnabled(!readerView && book != null);
        borrow.setEnabled(!readerView && book != null && book.availableCopies() > 0);
        borrow.setToolTipText(book != null && book.availableCopies() == 0 ? "No available copies" : null);
        BorrowingRecord loan = selected(loanTable, loanRows);
        returnLoan.setEnabled(loan != null && loan.isActive());
    }

    private void form(String title, String submit, List<Field> fields, Action save, Action onSaved) {
        JDialog dialog = new JDialog(this, title, true);
        JPanel pane = new JPanel(new GridBagLayout());
        pane.setBorder(BorderFactory.createEmptyBorder(13, 16, 13, 16));
        GridBagConstraints position = new GridBagConstraints();
        position.anchor = GridBagConstraints.WEST;
        position.insets = new Insets(5, 4, 5, 10);
        for (int row = 0; row < fields.size(); row++) {
            Field field = fields.get(row);
            JLabel label = new JLabel(field.label());
            label.setLabelFor(field.control());
            position.gridy = row;
            position.gridx = 0;
            pane.add(label, position);
            position.gridx = 1;
            position.fill = GridBagConstraints.HORIZONTAL;
            pane.add(field.control(), position);
            position.fill = GridBagConstraints.NONE;
        }

        JLabel error = new JLabel(" ");
        error.setForeground(ERROR);
        error.setPreferredSize(new Dimension(440, 25));
        position.gridy = fields.size();
        position.gridx = 0;
        position.gridwidth = 2;
        pane.add(error, position);

        JButton cancel = new JButton("Cancel");
        JButton confirm = new JButton(submit);
        cancel.addActionListener(event -> dialog.dispose());
        confirm.addActionListener(event -> {
            try {
                save.execute();
            } catch (LibraryException exception) {
                error.setText(exception.getMessage());
                return;
            } catch (SQLException exception) {
                error.setText(databaseError(exception));
                return;
            }
            dialog.dispose();
            run(onSaved);
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(cancel);
        buttons.add(confirm);
        position.gridy++;
        position.fill = GridBagConstraints.HORIZONTAL;
        pane.add(buttons, position);
        dialog.setContentPane(pane);
        dialog.getRootPane().setDefaultButton(confirm);
        dialog.getRootPane().registerKeyboardAction(event -> dialog.dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void run(Action task) {
        try {
            task.execute();
        } catch (LibraryException exception) {
            showStatus(exception.getMessage(), true);
        } catch (SQLException exception) {
            showStatus(databaseError(exception), true);
        }
    }

    private String databaseError(SQLException exception) {
        exception.printStackTrace(System.err);
        return "Database operation failed. Try again and check the log if it persists.";
    }

    private void showStatus(String message, boolean warning) {
        status.setText(message);
        status.setForeground(warning ? ERROR : MUTED);
    }

    private static <T> T selected(JTable table, Rows<T> model) {
        int index = table.getSelectedRow();
        return index == -1 ? null : model.get(table.convertRowIndexToModel(index));
    }

    private static JTable table(Rows<?> model, String name, int... widths) {
        JTable table = new JTable(model);
        table.getAccessibleContext().setAccessibleName(name);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowHeight(30);
        table.setShowVerticalLines(false);
        table.setGridColor(LINE);
        table.getTableHeader().setReorderingAllowed(false);
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        return table;
    }

    private record Field(String label, JComponent control) {
    }

    @FunctionalInterface
    private interface Action {
        void execute() throws SQLException;
    }
}
