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
@Import({BookImporter.class, ReaderImporter.class, RatingImporter.class})
class RatingImporterTest {

    private static final Path FIXTURES = Path.of("src", "test", "resources", "fixtures", "import");

    private final Path booksFile   = FIXTURES.resolve("books.csv");
    private final Path usersFile   = FIXTURES.resolve("users.csv");
    private final Path ratingsFile = FIXTURES.resolve("ratings.csv");

    // the place of every file in the import
    private final int booksFileNumber   = 1;
    private final int usersFileNumber   = 2;
    private final int ratingsFileNumber = 3;

    // the readers and books of the fixtures, the ratings of the file may only use them
    private final Integer[] userIds = {900001, 900002, 900003, 900004, 900006, 900007};
    private final String[]  isbns   = {"039482492X", "096788330X", "042511774X", "0345339703", "0451524934",
            "B00009ANY9"};

    @Autowired
    private BookImporter bookImporter;

    @Autowired
    private ReaderImporter readerImporter;

    @Autowired
    private RatingImporter importer;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @TempDir
    private Path rejectedDirectory;

    private Connection connection;
    private Path       rejectedFile;

    @BeforeEach
    void importBooksAndReaders() throws Exception {

        connection   = DataSourceUtils.getConnection(dataSource);
        rejectedFile = rejectedDirectory.resolve("rejected-ratings.csv");

        bookImporter.importFile(connection, booksFile, rejectedDirectory.resolve("rejected-books.csv"),
                booksFileNumber);
        readerImporter.importFile(connection, usersFile, rejectedDirectory.resolve("rejected-users.csv"),
                usersFileNumber);

    }

    @AfterEach
    void releaseConnection() {
        DataSourceUtils.releaseConnection(connection, dataSource);
    }

    @Test
    void importFile_shouldCountRowsByReason_whenFileHasInvalidRows() throws Exception {

        FileReport report = importer.importFile(connection, ratingsFile, rejectedFile, ratingsFileNumber);

        assertEquals(17, report.rowsRead());
        assertEquals(7, report.rowsImported());
        assertEquals(10, report.rowsRejected());
        assertEquals(1, report.rowsRejected(RejectReason.MALFORMED_ROW));
        assertEquals(1, report.rowsRejected(RejectReason.EMPTY_COLUMN));
        assertEquals(1, report.rowsRejected(RejectReason.INVALID_USER_ID));
        assertEquals(1, report.rowsRejected(RejectReason.UNKNOWN_USER));
        assertEquals(1, report.rowsRejected(RejectReason.INVALID_ISBN));
        assertEquals(1, report.rowsRejected(RejectReason.UNKNOWN_ISBN));
        assertEquals(1, report.rowsRejected(RejectReason.INVALID_RATING));
        assertEquals(3, report.rowsRejected(RejectReason.DUPLICATE_RATING));

    }

    @Test
    void importFile_shouldSaveRatingsThatPassTheRules_whenFileHasInvalidRows() throws Exception {

        importer.importFile(connection, ratingsFile, rejectedFile, ratingsFileNumber);

        assertEquals(7, countRatings());

    }

    @Test
    void importFile_shouldSaveZeroRating_whenRatingIsZero() throws Exception {

        importer.importFile(connection, ratingsFile, rejectedFile, ratingsFileNumber);

        assertEquals(0, scoreOf(900001, "096788330X"));

    }

    @Test
    void importFile_shouldKeepFirstRating_whenDuplicateIsLower() throws Exception {

        importer.importFile(connection, ratingsFile, rejectedFile, ratingsFileNumber);

        assertEquals(5, scoreOf(900002, "042511774X"));

    }

    @Test
    void importFile_shouldKeepHighestRating_whenDuplicateIsHigher() throws Exception {

        importer.importFile(connection, ratingsFile, rejectedFile, ratingsFileNumber);

        assertEquals(9, scoreOf(900003, "0345339703"));

    }

    @Test
    void importFile_shouldKeepOneRating_whenDuplicatesAreEqual() throws Exception {

        importer.importFile(connection, ratingsFile, rejectedFile, ratingsFileNumber);

        assertEquals(6, scoreOf(900004, "0451524934"));

    }

    @Test
    void importFile_shouldNormalizeIsbn_whenIsbnHasLowerCaseOrDash() throws Exception {

        importer.importFile(connection, ratingsFile, rejectedFile, ratingsFileNumber);

        assertEquals(7, scoreOf(900007, "B00009ANY9"));
        assertEquals(10, scoreOf(900007, "0345339703"));

    }

    @Test
    void importFile_shouldNotSaveRating_whenReaderOrBookIsUnknown() throws Exception {

        importer.importFile(connection, ratingsFile, rejectedFile, ratingsFileNumber);

        assertNull(scoreOfOrNull(900006, "B00009ANY9"));
        assertNull(scoreOfOrNull(900006, "0000000000"));

    }

    @Test
    void importFile_shouldWriteRejectedRows_whenFileHasInvalidRows() throws Exception {

        importer.importFile(connection, ratingsFile, rejectedFile, ratingsFileNumber);

        List<String> lines = Files.readAllLines(rejectedFile);

        assertEquals(11, lines.size());
        assertEquals(3, lines.stream().filter(line -> line.contains("duplicate rating: ")).count());
        assertEquals(1, lines.stream().filter(line -> line.contains("unknown user: ")).count());

    }

    @Test
    void importFile_shouldNotDuplicateData_whenImportRunsTwice() throws Exception {

        importer.importFile(connection, ratingsFile, rejectedFile, ratingsFileNumber);

        FileReport secondReport = importer.importFile(connection, ratingsFile, rejectedFile, ratingsFileNumber);

        assertEquals(7, countRatings());
        assertEquals(7, secondReport.rowsImported());

    }

    private int countRatings() {
        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM rating
                    JOIN reader ON reader.id = rating.reader_id
                WHERE reader.user_id = ANY (?)
                """, Integer.class, (Object) userIds);
    }

    private Integer scoreOf(int userId, String isbn) {
        return jdbcTemplate.queryForObject("""
                SELECT rating.score
                FROM rating
                    JOIN reader ON reader.id = rating.reader_id
                    JOIN book ON book.id = rating.book_id
                WHERE reader.user_id = ?
                    AND book.isbn = ?
                """, Integer.class, userId, isbn);
    }

    private Integer scoreOfOrNull(int userId, String isbn) {
        return jdbcTemplate.query("""
                SELECT rating.score
                FROM rating
                    JOIN reader ON reader.id = rating.reader_id
                    JOIN book ON book.id = rating.book_id
                WHERE reader.user_id = ?
                    AND book.isbn = ?
                """, result -> result.next() ? result.getInt(1) : null, userId, isbn);
    }

}
