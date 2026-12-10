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
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@PostgresDataJpaTest
@Import(ReaderImporter.class)
class ReaderImporterTest {

    private final Path usersFile  = Path.of("src", "test", "resources", "fixtures", "import", "users.csv");
    private final int  fileNumber = 2;

    // the readers that must be imported from the file
    private final Integer[] importedUserIds = {900001, 900002, 900003, 900004, 900006, 900007};

    @Autowired
    private ReaderImporter importer;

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
        rejectedFile = rejectedDirectory.resolve("rejected-users.csv");
    }

    @AfterEach
    void releaseConnection() {
        DataSourceUtils.releaseConnection(connection, dataSource);
    }

    @Test
    void importFile_shouldCountRowsByReason_whenFileHasInvalidRows() throws Exception {

        FileReport report = importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        assertEquals(10, report.rowsRead());
        assertEquals(6, report.rowsImported());
        assertEquals(4, report.rowsRejected());
        assertEquals(1, report.rowsRejected(RejectReason.MALFORMED_ROW));
        assertEquals(1, report.rowsRejected(RejectReason.INVALID_USER_ID));
        assertEquals(1, report.rowsRejected(RejectReason.NO_TAGS));
        assertEquals(1, report.rowsRejected(RejectReason.DUPLICATE_USER_ID));
        assertEquals(1, report.correctedValues("Age -> NULL"));
        assertEquals(1, report.correctedValues("Location -> part dropped"));

    }

    @Test
    void importFile_shouldSaveReadersThatPassTheRules_whenFileHasInvalidRows() throws Exception {

        importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        assertEquals(6, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reader WHERE user_id = ANY (?)",
                Integer.class, (Object) importedUserIds));

    }

    @Test
    void importFile_shouldSaveAge_whenAgeIsValid() throws Exception {

        importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        assertEquals(18, ageOf(900002));

    }

    @Test
    void importFile_shouldSaveNullAge_whenAgeIsNullOrNotValid() throws Exception {

        importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        assertNull(ageOf(900001));
        assertNull(ageOf(900003));

    }

    @Test
    void importFile_shouldLinkReaderToTags_whenLocationHasSeveralParts() throws Exception {

        importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        assertEquals(Set.of("austintest", "texastest", "usatest"), tagsOf(900004));

    }

    @Test
    void importFile_shouldLinkTagOnce_whenTagRepeatsInLocation() throws Exception {

        importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        assertEquals(Set.of("barcelonatest", "spaintest"), tagsOf(900006));

    }

    @Test
    void importFile_shouldSplitPartBySlash_whenPartHasSlash() throws Exception {

        importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        assertEquals(Set.of("ferrolt", "spaint", "alabamat"), tagsOf(900007));

    }

    @Test
    void importFile_shouldKeepValidParts_whenLocationHasEmptyPart() throws Exception {

        importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        assertEquals(Set.of("westontest"), tagsOf(900003));

    }

    @Test
    void importFile_shouldKeepFirstRow_whenUserIdIsDuplicated() throws Exception {

        importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        assertEquals(Set.of("teststadt", "testland"), tagsOf(900002));

    }

    @Test
    void importFile_shouldNotCreateTag_whenOnlyRejectedRowHasIt() throws Exception {

        importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tag WHERE name IN ('parisx', 'francex', 'otherx', 'placex', 'shortx')",
                Integer.class));

    }

    @Test
    void importFile_shouldWriteRejectedRows_whenFileHasInvalidRows() throws Exception {

        importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        List<String> lines = Files.readAllLines(rejectedFile);

        assertEquals(5, lines.size());
        assertEquals("\"User-ID\";\"Location\";\"Age\";\"Error\"", lines.getFirst());
        assertEquals(1, lines.stream().filter(line -> line.contains("no tags: ")).count());
        assertEquals(1, lines.stream().filter(line -> line.contains("duplicate user id: ")).count());

    }

    @Test
    void importFile_shouldNotDuplicateData_whenImportRunsTwice() throws Exception {

        importer.importFile(connection, usersFile, rejectedFile, fileNumber);
        int linksAfterFirstRun = countLinks();

        FileReport secondReport = importer.importFile(connection, usersFile, rejectedFile, fileNumber);

        assertEquals(6, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reader WHERE user_id = ANY (?)",
                Integer.class, (Object) importedUserIds));
        assertEquals(linksAfterFirstRun, countLinks());
        assertEquals(6, secondReport.rowsImported());

    }

    private int countLinks() {
        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM reader_tag
                    JOIN reader ON reader.id = reader_tag.reader_id
                WHERE reader.user_id = ANY (?)
                """, Integer.class, (Object) importedUserIds);
    }

    private Integer ageOf(int userId) {
        return jdbcTemplate.queryForObject("SELECT age FROM reader WHERE user_id = ?", Integer.class, userId);
    }

    private Set<String> tagsOf(int userId) {
        return Set.copyOf(jdbcTemplate.queryForList("""
                SELECT tag.name
                FROM reader_tag
                    JOIN reader ON reader.id = reader_tag.reader_id
                    JOIN tag ON tag.id = reader_tag.tag_id
                WHERE reader.user_id = ?
                """, String.class, userId));
    }

}
