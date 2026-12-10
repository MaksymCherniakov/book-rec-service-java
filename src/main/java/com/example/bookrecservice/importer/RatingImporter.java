package com.example.bookrecservice.importer;

import com.example.bookrecservice.importer.clean.IsbnNormalizer;
import com.example.bookrecservice.importer.clean.RatingValues;
import com.example.bookrecservice.importer.clean.ReaderValues;
import com.example.bookrecservice.importer.csv.CsvFile;
import com.example.bookrecservice.importer.csv.CsvRow;
import com.example.bookrecservice.importer.csv.RatingColumn;
import com.example.bookrecservice.importer.db.BatchInsert;
import com.example.bookrecservice.importer.db.SqlStatements;
import com.example.bookrecservice.importer.report.FileReport;
import com.example.bookrecservice.importer.report.ProgressLog;
import com.example.bookrecservice.importer.report.RejectReason;
import com.example.bookrecservice.importer.report.RejectedRowWriter;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Imports {@code ratings.csv}. A rating is saved only if its reader and its book were imported from {@code users.csv}
 * and {@code books.csv} in the same transaction, so the readers and books phases must run before this one. The rows
 * are inserted in batches into a temporary staging table, then one {@code INSERT ... ON CONFLICT} statement moves
 * them to the {@code rating} table.
 */
@Component
@SuppressWarnings("SqlResolve")
class RatingImporter implements FileImporter {

    private static final int FILE_NUMBER = 3;

    private static final String CREATE_STAGING_RATING = """
            CREATE TEMP TABLE IF NOT EXISTS staging_rating
            (
                user_id INTEGER     NOT NULL,
                isbn    VARCHAR(10) NOT NULL,
                score   SMALLINT    NOT NULL
            ) ON COMMIT DROP
            """;

    private static final String TRUNCATE_STAGING_RATING = "TRUNCATE staging_rating";

    private static final String INSERT_RATING = """
            INSERT INTO staging_rating (user_id, isbn, score)
            VALUES (CAST(? AS INTEGER), ?, CAST(? AS SMALLINT))
            """;

    private static final String ANALYZE_STAGING_RATING = "ANALYZE staging_rating";

    private static final String SELECT_USER_IDS = "SELECT user_id FROM staging_reader";

    private static final String SELECT_ISBNS = "SELECT isbn FROM staging_book";

    private static final String UPSERT_RATINGS = """
            INSERT INTO rating (reader_id, book_id, score)
                SELECT reader.id, book.id, stagingRating.score
                    FROM staging_rating stagingRating
                        JOIN reader ON reader.user_id = stagingRating.user_id
                        JOIN book ON book.isbn = stagingRating.isbn
                    ORDER BY reader.id, book.id
            ON CONFLICT (reader_id, book_id) DO UPDATE
            SET score = EXCLUDED.score
            WHERE rating.score IS DISTINCT FROM EXCLUDED.score
            """;

    @Override
    public FileReport importFile(Connection connection, Path inputFile, Path rejectedFile)
            throws IOException, SQLException {

        SqlStatements.execute(connection, CREATE_STAGING_RATING, TRUNCATE_STAGING_RATING);

        long totalRows;

        try (CsvFile counted = CsvFile.openRatings(inputFile)) {
            totalRows = counted.countRows();
        }

        FileReport   report  = new FileReport(inputFile.getFileName().toString(), FILE_NUMBER,
                                       DatasetImporter.FILE_COUNT, totalRows);
        Set<Integer> userIds = loadUserIds(connection);
        Set<String>  isbns   = loadIsbns(connection);

        try (CsvFile file = CsvFile.openRatings(inputFile);
             RowImporter rowImporter = new RowImporter(connection, rejectedFile, report, userIds, isbns)) {

            ProgressLog progress = new ProgressLog(report);

            while (file.hasNext()) {
                rowImporter.importRow(file.next());
                progress.update(file.percentRead());
            }

            rowImporter.finish();

        }

        SqlStatements.execute(connection, ANALYZE_STAGING_RATING, UPSERT_RATINGS);

        report.finish();

        return report;

    }

    private static Set<Integer> loadUserIds(Connection connection) throws SQLException {

        Set<Integer> userIds = new HashSet<>();

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(SELECT_USER_IDS)) {

            while (result.next()) {
                userIds.add(result.getInt(1));
            }

        }

        return userIds;

    }

    private static Set<String> loadIsbns(Connection connection) throws SQLException {

        Set<String> isbns = new HashSet<>();

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(SELECT_ISBNS)) {

            while (result.next()) {
                isbns.add(result.getString(1));
            }

        }

        return isbns;

    }

    private record PendingRating(CsvRow row, int userId, String isbn, int score) {
    }

    private static final class RowImporter implements AutoCloseable {

        private final FileReport                 report;
        private final Set<Integer>               userIds;
        private final Set<String>                isbns;
        private final RejectedRowWriter          rejected;
        private final BatchInsert                ratingInsert;
        private final Map<String, PendingRating> pendingRatings = new HashMap<>();

        private RowImporter(Connection connection, Path rejectedFile, FileReport report, Set<Integer> userIds,
                            Set<String> isbns) throws IOException, SQLException {

            this.report       = report;
            this.userIds      = userIds;
            this.isbns        = isbns;
            this.rejected     = new RejectedRowWriter(rejectedFile, report, RatingColumn.values());
            this.ratingInsert = BatchInsert.open(connection, INSERT_RATING);

        }

        private void finish() throws SQLException {

            for (PendingRating rating : pendingRatings.values()) {
                ratingInsert.row(Integer.toString(rating.userId()), rating.isbn(), Integer.toString(rating.score()));
                report.rowImported();
            }

            ratingInsert.finish();

        }

        @Override
        public void close() throws IOException, SQLException {
            try (rejected; ratingInsert) {
                // the two resources are closed by try-with-resources
            }
        }

        private void importRow(CsvRow row) throws IOException {

            report.rowRead();

            if (row.malformed()) {
                rejected.reject(row, RejectReason.MALFORMED_ROW, null);
                return;
            }

            for (RatingColumn column : RatingColumn.values()) {
                if (row.get(column).isBlank()) {
                    rejected.reject(row, RejectReason.EMPTY_COLUMN, column);
                    return;
                }
            }

            Integer userId = ReaderValues.parseUserId(row.get(RatingColumn.USER_ID));

            if (userId == null) {
                rejected.reject(row, RejectReason.INVALID_USER_ID, RatingColumn.USER_ID);
                return;
            }

            if (!userIds.contains(userId)) {
                rejected.reject(row, RejectReason.UNKNOWN_USER, RatingColumn.USER_ID);
                return;
            }

            Optional<String> isbn = IsbnNormalizer.normalize(row.get(RatingColumn.ISBN));

            if (isbn.isEmpty()) {
                rejected.reject(row, RejectReason.INVALID_ISBN, RatingColumn.ISBN);
                return;
            }

            if (!isbns.contains(isbn.get())) {
                rejected.reject(row, RejectReason.UNKNOWN_ISBN, RatingColumn.ISBN);
                return;
            }

            Integer score = RatingValues.parseRating(row.get(RatingColumn.RATING));

            if (score == null) {
                rejected.reject(row, RejectReason.INVALID_RATING, RatingColumn.RATING);
                return;
            }

            keepHighest(new PendingRating(row, userId, isbn.get(), score));

        }

        /** For the same reader and book the highest rating stays, if they are equal - the first one. */
        private void keepHighest(PendingRating current) throws IOException {

            String key = current.userId() + " " + current.isbn();

            PendingRating previous = pendingRatings.get(key);

            if (previous == null) {
                pendingRatings.put(key, current);
            } else if (current.score() > previous.score()) {
                pendingRatings.put(key, current);
                rejected.reject(previous.row(), RejectReason.DUPLICATE_RATING, RatingColumn.ISBN);
            } else {
                rejected.reject(current.row(), RejectReason.DUPLICATE_RATING, RatingColumn.ISBN);
            }

        }

    }

}
