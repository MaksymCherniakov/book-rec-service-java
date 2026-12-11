package com.example.bookrecservice.importer;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.config.ImportProperties;
import com.example.bookrecservice.importer.db.StaleRows;
import com.example.bookrecservice.importer.report.FileReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@PostgresDataJpaTest
@Import({DatasetImporter.class, BookImporter.class, ReaderImporter.class, RatingImporter.class, StaleRows.class})
@EnableConfigurationProperties(ImportProperties.class)
@TestPropertySource(properties = {
        "app.import.input-dir=src/test/resources/fixtures/import",
        "app.import.rejected-dir=target/test-rejected"
})
class DatasetImporterTest {

    private static final Path FIXTURES = Path.of("src", "test", "resources", "fixtures", "import");

    // the rows that are in the database before the import, but not in the files
    private final String  staleAuthor    = "Stale Author";
    private final String  stalePublisher = "Stale Publisher";
    private final String  staleIsbn      = "0000000019";
    private final Integer staleUserId    = 900099;
    private final String  staleTag       = "staletag";

    // the rows of the files that must be in the database after the import
    private final Integer[] userIds = {900001, 900002, 900003, 900004, 900006, 900007};
    private final String[]  isbns   = {"039482492X", "096788330X", "042511774X", "0345339703", "0451524934",
            "B00009ANY9"};

    @Autowired
    private DatasetImporter importer;

    @Autowired
    private BookImporter bookImporter;

    @Autowired
    private ReaderImporter readerImporter;

    @Autowired
    private RatingImporter ratingImporter;

    @Autowired
    private StaleRows staleRows;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @TempDir
    private Path directory;

    @BeforeEach
    void saveStaleRows() {

        Long authorId = jdbcTemplate.queryForObject("INSERT INTO author (name) VALUES (?) RETURNING id", Long.class,
                staleAuthor);
        Long publisherId = jdbcTemplate.queryForObject("INSERT INTO publisher (name) VALUES (?) RETURNING id",
                Long.class, stalePublisher);
        Long bookId = jdbcTemplate.queryForObject("""
                INSERT INTO book (isbn, title, author_id, publisher_id, image_url_small, image_url_medium,
                    image_url_large)
                VALUES (?, 'Stale Book', ?, ?, 'http://s', 'http://m', 'http://l')
                RETURNING id
                """, Long.class, staleIsbn, authorId, publisherId);
        Long readerId = jdbcTemplate.queryForObject("INSERT INTO reader (user_id) VALUES (?) RETURNING id",
                Long.class, staleUserId);
        Long tagId = jdbcTemplate.queryForObject("INSERT INTO tag (name) VALUES (?) RETURNING id", Long.class,
                staleTag);

        jdbcTemplate.update("INSERT INTO reader_tag (reader_id, tag_id) VALUES (?, ?)", readerId, tagId);
        jdbcTemplate.update("INSERT INTO rating (reader_id, book_id, score) VALUES (?, ?, 5)", readerId, bookId);

    }

    @Test
    void importAll_shouldReturnReportOfEachFile_whenFilesAreValid() throws Exception {

        List<FileReport> reports = importer.importAll();

        assertEquals(3, reports.size());
        assertEquals(6, reports.get(0).rowsImported());
        assertEquals(6, reports.get(1).rowsImported());
        assertEquals(7, reports.get(2).rowsImported());

    }

    @Test
    void importAll_shouldDeleteRowsThatAreNotInFiles_whenDatabaseHasThem() throws Exception {

        importer.importAll();

        assertEquals(0, count("SELECT COUNT(*) FROM author WHERE name = ?", staleAuthor));
        assertEquals(0, count("SELECT COUNT(*) FROM publisher WHERE name = ?", stalePublisher));
        assertEquals(0, count("SELECT COUNT(*) FROM book WHERE isbn = ?", staleIsbn));
        assertEquals(0, count("SELECT COUNT(*) FROM reader WHERE user_id = ?", staleUserId));
        assertEquals(0, count("SELECT COUNT(*) FROM tag WHERE name = ?", staleTag));

    }

    @Test
    void importAll_shouldKeepRowsFromFiles_whenStaleRowsAreDeleted() throws Exception {

        importer.importAll();

        assertEquals(6, count("SELECT COUNT(*) FROM book WHERE isbn = ANY (?)", (Object) isbns));
        assertEquals(6, count("SELECT COUNT(*) FROM reader WHERE user_id = ANY (?)", (Object) userIds));

    }

    @Test
    void importAll_shouldNotChangeData_whenImportRunsTwice() throws Exception {

        importer.importAll();
        long bookIdSum = count("SELECT SUM(id) FROM book");
        long ratings   = count("SELECT COUNT(*) FROM rating");

        List<FileReport> secondReports = importer.importAll();

        assertEquals(bookIdSum, count("SELECT SUM(id) FROM book"));
        assertEquals(ratings, count("SELECT COUNT(*) FROM rating"));
        assertEquals(7, secondReports.get(2).rowsImported());

    }

    @Test
    void importAll_shouldFailBeforeWriting_whenFileIsMissing() throws Exception {

        Files.copy(FIXTURES.resolve("books.csv"), directory.resolve("books.csv"));

        DatasetImporter importer = importerFor(directory);

        IllegalStateException exception = assertThrows(IllegalStateException.class, importer::importAll);

        assertTrue(exception.getMessage().contains("users.csv"));

    }

    @Test
    void importAll_shouldNotWriteAnything_whenHeaderOfLastFileIsWrong() throws Exception {

        Files.copy(FIXTURES.resolve("books.csv"), directory.resolve("books.csv"));
        Files.copy(FIXTURES.resolve("users.csv"), directory.resolve("users.csv"));
        Files.writeString(directory.resolve("ratings.csv"), "\"A\";\"B\";\"C\"\n");

        long booksBefore = count("SELECT COUNT(*) FROM book");

        DatasetImporter importer = importerFor(directory);

        assertThrows(IOException.class, importer::importAll);

        assertEquals(booksBefore, count("SELECT COUNT(*) FROM book"));
        assertEquals(1, count("SELECT COUNT(*) FROM book WHERE isbn = ?", staleIsbn));

    }

    private DatasetImporter importerFor(Path inputDirectory) throws SQLException {

        ImportProperties properties = new ImportProperties(inputDirectory, directory.resolve("rejected"), false);

        return new DatasetImporter(properties, dataSource,
                bookImporter, readerImporter, ratingImporter, staleRows);

    }

    private long count(String sql, Object... arguments) {
        return jdbcTemplate.queryForObject(sql, Long.class, arguments);
    }

}
