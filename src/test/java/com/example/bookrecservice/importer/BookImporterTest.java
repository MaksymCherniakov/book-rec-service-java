package com.example.bookrecservice.importer;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.importer.report.FileReport;
import com.example.bookrecservice.importer.report.RejectReason;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceUtils;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@PostgresDataJpaTest
@Import(BookImporter.class)
class BookImporterTest {

    private final Path booksFile  = Path.of("src", "test", "resources", "fixtures", "import", "books.csv");
    private final int  fileNumber = 1;

    // the books that must be imported from the file
    private final String[] importedIsbns = {"039482492X", "096788330X", "042511774X", "0345339703", "0451524934",
            "B00009ANY9"};

    @Autowired
    private BookImporter importer;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @TempDir
    private Path rejectedDirectory;

    private Connection connection;
    private Path       rejectedFile;

    @BeforeEach
    void openConnection() {
        connection   = DataSourceUtils.getConnection(dataSource);
        rejectedFile = rejectedDirectory.resolve("rejected-books.csv");
    }

    @AfterEach
    void releaseConnection() {
        DataSourceUtils.releaseConnection(connection, dataSource);
    }

    @Test
    void importFile_shouldCountRowsByReason_whenFileHasInvalidRows() throws Exception {

        FileReport report = importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        assertEquals(12, report.rowsRead());
        assertEquals(6, report.rowsImported());
        assertEquals(6, report.rowsRejected());
        assertEquals(2, report.rowsRejected(RejectReason.DUPLICATE_ISBN));
        assertEquals(1, report.rowsRejected(RejectReason.INVALID_ISBN));
        assertEquals(1, report.rowsRejected(RejectReason.INVALID_URL));
        assertEquals(1, report.rowsRejected(RejectReason.MALFORMED_ROW));
        assertEquals(1, report.rowsRejected(RejectReason.EMPTY_COLUMN));
        assertEquals(2, report.correctedValues("Year-Of-Publication -> NULL"));

    }

    @Test
    void importFile_shouldSaveBooksThatPassTheRules_whenFileHasInvalidRows() throws Exception {

        importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        assertEquals(6, countBooks());

    }

    @Test
    void importFile_shouldSaveCleanedTitle_whenTitleHasEntityAndEscapedQuotes() throws Exception {

        importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        assertEquals("C is for Clown: A Circus of \"C\" Words, (Bright & early books for beginning beginners)",
                titleOf("039482492X"));

    }

    @Test
    void importFile_shouldSaveNullYear_whenYearIsNotValid() throws Exception {

        importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        assertNull(yearOf("096788330X"));
        assertNull(yearOf("0451524934"));

    }

    @Test
    void importFile_shouldSaveYear_whenYearHasSpaces() throws Exception {

        importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        assertEquals(2001, yearOf("B00009ANY9"));

    }

    @Test
    void importFile_shouldKeepFirstRow_whenIsbnIsDuplicatedWithDifferentTitle() throws Exception {

        importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        assertEquals("The Hobbit", titleOf("0345339703"));

    }

    @Test
    void importFile_shouldCreateOneAuthor_whenNamesDifferOnlyInCase() throws Exception {

        importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        List<String> names = jdbcTemplate.queryForList(
                "SELECT name FROM author WHERE LOWER(name) = 'mike smith'", String.class);

        assertEquals(List.of("Mike Smith"), names);

    }

    @Test
    void importFile_shouldCreateOnePublisher_whenNamesDifferOnlyInCase() throws Exception {

        importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        List<String> names = jdbcTemplate.queryForList(
                "SELECT name FROM publisher WHERE LOWER(name) = 'scholastic'", String.class);

        assertEquals(List.of("Scholastic"), names);

    }

    @Test
    void importFile_shouldFormatInitials_whenAuthorHasInitials() throws Exception {

        importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        List<String> names = jdbcTemplate.queryForList(
                "SELECT name FROM author WHERE LOWER(name) = 'c. s. lewis'", String.class);

        assertEquals(List.of("C. S. Lewis"), names);

    }

    @Test
    void importFile_shouldNotCreateAuthorAndPublisher_whenOnlyRejectedRowHasThem() throws Exception {

        importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM author WHERE name = 'Rejected Author'", Integer.class));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM publisher WHERE name = 'Rejected Publisher'", Integer.class));

    }

    @Test
    void importFile_shouldWriteRejectedRows_whenFileHasInvalidRows() throws Exception {

        importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        List<String> lines = Files.readAllLines(rejectedFile);

        assertEquals(7, lines.size());
        assertEquals(2, lines.stream().filter(line -> line.contains("duplicate isbn: ")).count());
        assertEquals(1, lines.stream().filter(line -> line.contains("malformed row: ")).count());
        assertEquals(2, lines.stream()
                .filter(line -> line.contains("the ISBN is already imported from an earlier row")).count());

    }

    @Test
    void importFile_shouldNotDuplicateData_whenImportRunsTwice() throws Exception {

        importer.importFile(connection, booksFile, rejectedFile, fileNumber);
        int authorsAfterFirstRun = countAuthors();

        FileReport secondReport = importer.importFile(connection, booksFile, rejectedFile, fileNumber);

        assertEquals(6, countBooks());
        assertEquals(authorsAfterFirstRun, countAuthors());
        assertEquals(6, secondReport.rowsImported());

    }

    private int countBooks() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM book WHERE isbn = ANY (?)", Integer.class,
                (Object) importedIsbns);
    }

    private int countAuthors() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM author", Integer.class);
    }

    private String titleOf(String isbn) {
        return jdbcTemplate.queryForObject("SELECT title FROM book WHERE isbn = ?", String.class, isbn);
    }

    private Integer yearOf(String isbn) {
        return jdbcTemplate.queryForObject("SELECT publication_year FROM book WHERE isbn = ?", Integer.class, isbn);
    }

}
