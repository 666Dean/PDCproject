# Library Management System

Assignment 2 for COMP603 / ENSE600 (2026 CJLU). The application extends the library workflows shown in the Project 1 demonstration: catalogue management and search, member registration, borrowing, returns and loan history.

## Build and run

Use JDK 17 or higher. On Windows, run the following from this directory in PowerShell:

```powershell
.\mvnw.cmd clean verify
java -jar target/library-management-2.0.0.jar
```

On macOS or Linux, run `./mvnw clean verify` and then the same `java -jar` command. The first Maven run downloads dependencies. If Maven is already installed, `mvn clean verify` also works.

Derby creates an empty database under `data/library-db` on first launch. A restart in the same working directory reuses that database. The default GUI opens the staff workspace. Use **Open reader view** to show only catalogue search and availability. This is a change of UI mode for the local application. The app does not require logins or any account credentials.

The original console workflow is available using the same Derby database:

```powershell
java -jar target/library-management-2.0.0.jar --console
```

Close the GUI before opening the console on the same database in another process. For an independent demonstration, run with `-Dlibrary.data.dir=demo-data` before `-jar`. Project 1's data-file serializer and data file were unavailable, so Project 2 starts a separate Derby store.

## Quick verification

1. In **Catalogue**, add book `B100` with one copy. Edit its title and search by ID or part of its title.
2. In **Members**, register `M100`. Return to the catalogue, select the book and choose **Borrow selected book**. Select the member and confirm. Availability becomes zero.
3. Open **Loan history**. The new loan is active. Close and reopen the application to check persistence.
4. Select the active row and choose **Return selected loan**. Confirm the return. The row becomes returned and the catalogue shows one available copy.
5. Run the build command above to execute the JUnit 4 suite.

## Code structure

- `ui`: Swing and console input, navigation and feedback. The `Rows` table model adapts domain records for Swing.
- `service`: catalogue and member validation, plus business rules for borrowing and returns.
- `persistence`: prepared JDBC statements in the DAOs, schema bootstrap and transaction boundaries in `DerbyDatabase`.
- `domain`: book, member and loan projections. `Main` wires the application.
- `src/test`: JUnit 4 tests using independent Derby databases, including an on-disk reopen test.

The catalogue treats percent and underscore as literal characters. See `LibraryTest.catalogueTreatsPercentAndUnderscoreAsLiteralCharacters` and the corresponding Git commit.
