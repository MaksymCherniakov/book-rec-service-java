package com.example.bookrecservice.importer;

import com.example.bookrecservice.importer.clean.LocationParser;
import com.example.bookrecservice.importer.clean.LocationTags;
import com.example.bookrecservice.importer.clean.ReaderValues;
import com.example.bookrecservice.importer.csv.CsvFile;
import com.example.bookrecservice.importer.csv.CsvRow;
import com.example.bookrecservice.importer.csv.ReaderColumn;
import com.example.bookrecservice.importer.db.BatchInsert;
import com.example.bookrecservice.importer.db.SqlStatements;
import com.example.bookrecservice.importer.report.FileReport;
import com.example.bookrecservice.importer.report.ProgressLog;
import com.example.bookrecservice.importer.report.RejectReason;
import com.example.bookrecservice.importer.report.RejectedRowWriter;
import com.example.bookrecservice.importer.report.RowLog;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

/**
 * Imports {@code users.csv}: readers, tags and the links between them. The rows are first inserted in batches into
 * temporary staging tables, then {@code INSERT ... ON CONFLICT} statements move them to the real tables. The staging
 * tables live until the end of the transaction, so the import must run in a transaction.
 */
@Component
@SuppressWarnings("SqlResolve")
class ReaderImporter implements FileImporter {

    private static final int FILE_NUMBER = 2;

    private static final String UNKNOWN_AGE = "NULL";

    private static final String CREATE_STAGING_TAG = """
            CREATE TEMP TABLE IF NOT EXISTS staging_tag
            (
                name TEXT NOT NULL
            ) ON COMMIT DROP
            """;

    private static final String CREATE_STAGING_READER = """
            CREATE TEMP TABLE IF NOT EXISTS staging_reader
            (
                user_id INTEGER NOT NULL,
                age     SMALLINT
            ) ON COMMIT DROP
            """;

    private static final String CREATE_STAGING_READER_TAG = """
            CREATE TEMP TABLE IF NOT EXISTS staging_reader_tag
            (
                user_id  INTEGER NOT NULL,
                tag_name TEXT    NOT NULL
            ) ON COMMIT DROP
            """;

    private static final String TRUNCATE_STAGING_TABLES = "TRUNCATE staging_tag, staging_reader, staging_reader_tag";

    private static final String INSERT_TAG = "INSERT INTO staging_tag (name) VALUES (?)";

    private static final String INSERT_READER = """
            INSERT INTO staging_reader (user_id, age)
            VALUES (CAST(? AS INTEGER), CAST(? AS SMALLINT))
            """;

    private static final String INSERT_READER_TAG = """
            INSERT INTO staging_reader_tag (user_id, tag_name)
            VALUES (CAST(? AS INTEGER), ?)
            """;

    private static final String ANALYZE_STAGING_TAG = "ANALYZE staging_tag";

    private static final String ANALYZE_STAGING_READER = "ANALYZE staging_reader";

    private static final String ANALYZE_STAGING_READER_TAG = "ANALYZE staging_reader_tag";

    private static final String UPSERT_TAGS = """
            INSERT INTO tag (name)
                SELECT name
                    FROM staging_tag
            ON CONFLICT (name) DO NOTHING
            """;

    private static final String UPSERT_READERS = """
            INSERT INTO reader (user_id, age)
                SELECT user_id, age
                    FROM staging_reader
                    ORDER BY user_id
            ON CONFLICT (user_id) DO UPDATE
            SET age = EXCLUDED.age
            WHERE reader.age IS DISTINCT FROM EXCLUDED.age
            """;

    private static final String UPSERT_READER_TAGS = """
            INSERT INTO reader_tag (reader_id, tag_id)
                SELECT reader.id, tag.id
                    FROM staging_reader_tag stagingReaderTag
                        JOIN reader ON reader.user_id = stagingReaderTag.user_id
                        JOIN tag ON tag.name = stagingReaderTag.tag_name
                    ORDER BY reader.id, tag.id
            ON CONFLICT DO NOTHING
            """;

    @Override
    public FileReport importFile(Connection connection, Path inputFile, Path rejectedFile)
            throws IOException, SQLException {

        SqlStatements.execute(connection, CREATE_STAGING_TAG, CREATE_STAGING_READER, CREATE_STAGING_READER_TAG,
                TRUNCATE_STAGING_TABLES);

        long totalRows;

        try (CsvFile counted = CsvFile.openReaders(inputFile)) {
            totalRows = counted.countRows();
        }

        FileReport  report   = new FileReport(inputFile.getFileName().toString(), FILE_NUMBER,
                                       DatasetImporter.FILE_COUNT, totalRows);
        Set<String> tagNames = new HashSet<>();

        try (CsvFile file = CsvFile.openReaders(inputFile);
             RowImporter rowImporter = new RowImporter(connection, rejectedFile, report, tagNames)) {

            ProgressLog progress = new ProgressLog(report);

            while (file.hasNext()) {
                rowImporter.importRow(file.next());
                progress.update(file.percentRead());
            }

            rowImporter.finish();

        }

        BatchInsert.insertAll(connection, INSERT_TAG, tagNames);

        SqlStatements.execute(connection, ANALYZE_STAGING_TAG, ANALYZE_STAGING_READER, ANALYZE_STAGING_READER_TAG,
                UPSERT_TAGS, UPSERT_READERS, UPSERT_READER_TAGS);

        report.finish();

        return report;

    }

    /** Owns the rejected file and the two batches, so closing it closes all three. */
    private static final class RowImporter implements AutoCloseable {

        private final FileReport        report;
        private final Set<String>       tagNames;
        private final RejectedRowWriter rejected;
        private final BatchInsert       readerInsert;
        private final BatchInsert       readerTagInsert;
        private final LocationParser    locations       = new LocationParser();
        private final Set<Integer>      importedUserIds = new HashSet<>();

        private RowImporter(Connection connection, Path rejectedFile, FileReport report, Set<String> tagNames) throws IOException, SQLException {

            this.report          = report;
            this.tagNames        = tagNames;
            this.rejected        = new RejectedRowWriter(rejectedFile, report, ReaderColumn.values());
            this.readerInsert    = BatchInsert.open(connection, INSERT_READER);
            this.readerTagInsert = BatchInsert.open(connection, INSERT_READER_TAG);

        }

        private void finish() throws SQLException {
            readerInsert.finish();
            readerTagInsert.finish();
        }

        @Override
        public void close() throws IOException, SQLException {
            try (rejected; readerInsert; readerTagInsert) {
                // the three resources are closed by try-with-resources
            }
        }

        /** Checks the row, then adds it to the batches of the staging tables, or rejects it. */
        private void importRow(CsvRow row) throws IOException, SQLException {

            report.rowRead();

            if (row.malformed()) {
                rejected.reject(row, RejectReason.MALFORMED_ROW, null);
                return;
            }

            Integer userId = ReaderValues.parseUserId(row.get(ReaderColumn.USER_ID));

            if (userId == null) {
                rejected.reject(row, RejectReason.INVALID_USER_ID, ReaderColumn.USER_ID);
                return;
            }

            LocationTags location = locations.parse(row.get(ReaderColumn.LOCATION));

            if (location.tags().isEmpty()) {
                rejected.reject(row, RejectReason.NO_TAGS, ReaderColumn.LOCATION);
                return;
            }

            if (!importedUserIds.add(userId)) {
                rejected.reject(row, RejectReason.DUPLICATE_USER_ID, ReaderColumn.USER_ID);
                return;
            }

            Integer age = ReaderValues.parseAge(row.get(ReaderColumn.AGE));

            if (age == null && !UNKNOWN_AGE.equals(row.get(ReaderColumn.AGE).strip())) {

                report.valueCorrected(ReaderColumn.AGE.csvName() + " -> NULL");

                if (RowLog.LOG.isInfoEnabled()) {
                    RowLog.LOG.info("{} line {}: age {} -> NULL, user {}", report.fileName(), row.line(),
                            row.get(ReaderColumn.AGE), userId);
                }

            }

            if (location.partDropped()) {

                report.valueCorrected(ReaderColumn.LOCATION.csvName() + " -> part dropped");

                if (RowLog.LOG.isInfoEnabled()) {
                    RowLog.LOG.info("{} line {}: part of location '{}' dropped, user {}", report.fileName(), row.line(),
                            row.get(ReaderColumn.LOCATION), userId);
                }

            }

            readerInsert.row(userId.toString(), age == null ? null : age.toString());

            for (String tag : location.tags()) {
                tagNames.add(tag);
                readerTagInsert.row(userId.toString(), tag);
            }

            report.rowImported();

        }

    }

}
