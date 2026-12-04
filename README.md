# Library Management System

Assignment 2 for COMP603 / ENSE600 (2026 CJLU). The application extends the library workflows documented in the Project 1 report and demonstration.

## Build and run

Use JDK 17 or higher. On Windows, run the following from this directory in PowerShell:

```powershell
.\mvnw.cmd clean verify
java -jar target/library-management-2.0.0.jar
```

On macOS or Linux, run `./mvnw clean verify` and then the same `java -jar` command. The first Maven run downloads dependencies. If Maven is already installed, `mvn clean verify` also works.

Derby creates an empty embedded database under `data/library-db` on first launch, and subsequent launches in the same working directory reuse that database automatically. The GUI opens in the staff workspace by default; clicking **Open reader view** hides the staff-only tabs and catalogue editing controls so readers can search the catalogue and check copy availability directly. No login or account credentials are required.

The original Project 1 console workflow remains available against the same Derby database:

```powershell
java -jar target/library-management-2.0.0.jar --console
```

Close the GUI before launching the console against the same database directory, since embedded Derby allows one process per database at a time. To run an isolated demonstration against a fresh store, pass `-Dlibrary.data.dir=demo-data` before `-jar`. Project 2 replaces Project 1's flat-file persistence with this embedded Derby relational store.

## Quick verification

1. In **Catalogue**, add book `B100` with one copy. Edit its title and search by ID or part of its title.
2. In **Members**, register `M100`. Return to the catalogue, select the book and choose **Borrow selected book**. Select the member and confirm. Availability becomes zero.
3. Open **Loan history**. The new loan is active. Close and reopen the application to check persistence.
4. Find the loan by entering its ID or the start of its ID in **Loan history**. Select the matching active row, choose **Return selected loan**, and check the ID, book and member in the confirmation. The row becomes returned and the catalogue shows one available copy.
5. Run the build command above to execute the JUnit 4 suite.

## Code structure

- `ui`: Swing and console input, navigation and feedback. The `Rows` table model adapts domain records for Swing.
- `service`: catalogue and member validation, plus business rules for borrowing and returns.
- `persistence`: prepared JDBC statements in the DAOs, schema bootstrap and transaction boundaries in `DerbyDatabase`.
- `domain`: books, members and loans. `Member` extends the Project 1 `LibraryUser` abstraction. `Main` wires the application.
- `src/test`: JUnit 4 tests using independent Derby databases, including an on-disk reopen test.

The catalogue treats percent and underscore as literal characters. See `LibraryTest.catalogueTreatsPercentAndUnderscoreAsLiteralCharacters` and the corresponding Git commit.

## Project 1 requirements in this version

| Requirement | Project 2 workflow |
| --- | --- |
| FR-1, FR-2 and FR-3 | Staff add and edit books. Staff and readers search by ID or title and see total and available quantities. |
| FR-4 and FR-5 | Staff register unique members and check out an available copy. |
| FR-6 and FR-7 | Staff find a loan by its record ID, confirm its return and review active or returned loans. |
| FR-8 and FR-9 | Derby persists the same data across launches. Both interfaces report invalid input and missing search results. |
