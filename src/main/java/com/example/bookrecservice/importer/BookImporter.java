package com.example.bookrecservice.importer;

import com.example.bookrecservice.importer.clean.BookValues;
import com.example.bookrecservice.importer.clean.IsbnNormalizer;
import com.example.bookrecservice.importer.clean.NameDirectory;
import com.example.bookrecservice.importer.clean.NameValue;
import com.example.bookrecservice.importer.clean.TextCleaner;
import com.example.bookrecservice.importer.csv.BookColumn;
import com.example.bookrecservice.importer.csv.CsvFile;
import com.example.bookrecservice.importer.csv.CsvRow;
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
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Imports {@code books.csv}. The rows are first inserted in batches into temporary staging tables, then three
 * {@code INSERT ... ON CONFLICT} statements move them to the real tables. The staging tables live until the end of the
 * transaction, so the import must run in a transaction.
 */
@Component
@SuppressWarnings("SqlResolve")
class BookImporter implements FileImporter {

    private static final int FILE_NUMBER = 1;

    /** All columns except the year. */
    private static final Set<BookColumn> REQUIRED_COLUMNS = EnumSet.complementOf(EnumSet.of(BookColumn.YEAR));

    /** The three cover columns go one after another in {@link BookColumn}. */
    private static final Set<BookColumn> URL_COLUMNS = EnumSet.range(BookColumn.IMAGE_SMALL, BookColumn.IMAGE_LARGE);

    private static final String CREATE_STAGING_AUTHOR = """
            CREATE TEMP TABLE IF NOT EXISTS staging_author
            (
                name TEXT NOT NULL
            ) ON COMMIT DROP
            """;

    private static final String CREATE_STAGING_PUBLISHER = """
            CREATE TEMP TABLE IF NOT EXISTS staging_publisher
            (
                name TEXT NOT NULL
            ) ON COMMIT DROP
            """;

    private static final String CREATE_STAGING_BOOK = """
            CREATE TEMP TABLE IF NOT EXISTS staging_book
            (
                isbn             VARCHAR(10) NOT NULL,
                title            TEXT        NOT NULL,
                author_name      TEXT        NOT NULL,
                publisher_name   TEXT        NOT NULL,
                publication_year SMALLINT,
                image_url_small  TEXT        NOT NULL,
                image_url_medium TEXT        NOT NULL,
                image_url_large  TEXT        NOT NULL
            ) ON COMMIT DROP
            """;

    private static final String TRUNCATE_STAGING_TABLES = "TRUNCATE staging_author, staging_publisher, staging_book";

    private static final String INSERT_AUTHOR = "INSERT INTO staging_author (name) VALUES (?)";

    private static final String INSERT_PUBLISHER = "INSERT INTO staging_publisher (name) VALUES (?)";

    private static final String INSERT_BOOK = """
            INSERT INTO staging_book (isbn, title, author_name, publisher_name, publication_year, image_url_small,
                image_url_medium, image_url_large)
            VALUES (?, ?, ?, ?, CAST(? AS SMALLINT), ?, ?, ?)
            """;

    private static final String ANALYZE_STAGING_AUTHOR = "ANALYZE staging_author";

    private static final String ANALYZE_STAGING_PUBLISHER = "ANALYZE staging_publisher";

    private static final String ANALYZE_STAGING_BOOK = "ANALYZE staging_book";

    private static final String UPSERT_AUTHORS = """
            INSERT INTO author (name)
                SELECT name
                    FROM staging_author
            ON CONFLICT ((LOWER(name))) DO UPDATE
            SET name = EXCLUDED.name
            """;

    private static final String UPSERT_PUBLISHERS = """
            INSERT INTO publisher (name)
                SELECT name
                    FROM staging_publisher
            ON CONFLICT ((LOWER(name))) DO UPDATE
            SET name = EXCLUDED.name
            """;

    private static final String UPSERT_BOOKS = """
            INSERT INTO book (isbn, title, author_id, publisher_id, publication_year, image_url_small,
                image_url_medium, image_url_large)
                SELECT stagingBook.isbn, stagingBook.title, author.id, publisher.id, stagingBook.publication_year,
                    stagingBook.image_url_small, stagingBook.image_url_medium, stagingBook.image_url_large
                    FROM staging_book stagingBook
                        JOIN author ON LOWER(author.name) = LOWER(stagingBook.author_name)
                        JOIN publisher ON LOWER(publisher.name) = LOWER(stagingBook.publisher_name)
                    ORDER BY stagingBook.isbn
            ON CONFLICT (isbn) DO UPDATE
            SET
                title            = EXCLUDED.title,
                author_id        = EXCLUDED.author_id,
                publisher_id     = EXCLUDED.publisher_id,
                publication_year = EXCLUDED.publication_year,
                image_url_small  = EXCLUDED.image_url_small,
                image_url_medium = EXCLUDED.image_url_medium,
                image_url_large  = EXCLUDED.image_url_large
            WHERE (book.title, book.author_id, book.publisher_id, book.publication_year, book.image_url_small,
                book.image_url_medium, book.image_url_large)
                IS DISTINCT FROM (EXCLUDED.title, EXCLUDED.author_id, EXCLUDED.publisher_id,
                EXCLUDED.publication_year, EXCLUDED.image_url_small, EXCLUDED.image_url_medium,
                EXCLUDED.image_url_large)
            """;

    @Override
    public FileReport importFile(Connection connection, Path inputFile, Path rejectedFile)
            throws IOException, SQLException {

        SqlStatements.execute(connection, CREATE_STAGING_AUTHOR, CREATE_STAGING_PUBLISHER, CREATE_STAGING_BOOK,
                TRUNCATE_STAGING_TABLES);

        long totalRows;

        try (CsvFile counted = CsvFile.openBooks(inputFile)) {
            totalRows = counted.countRows();
        }

        FileReport    report     = new FileReport(inputFile.getFileName().toString(), FILE_NUMBER,
                                           DatasetImporter.FILE_COUNT, totalRows);
        NameDirectory authors    = NameDirectory.authors();
        NameDirectory publishers = NameDirectory.publishers();

        try (CsvFile file = CsvFile.openBooks(inputFile);
             RowImporter rowImporter = new RowImporter(connection, rejectedFile, report, authors, publishers)) {

            ProgressLog progress = new ProgressLog(report);

            while (file.hasNext()) {
                rowImporter.importRow(file.next());
                progress.update(file.percentRead());
            }

            rowImporter.finish();

        }

        BatchInsert.insertAll(connection, INSERT_AUTHOR, authors.names());
        BatchInsert.insertAll(connection, INSERT_PUBLISHER, publishers.names());

        SqlStatements.execute(connection, ANALYZE_STAGING_AUTHOR, ANALYZE_STAGING_PUBLISHER, ANALYZE_STAGING_BOOK,
                UPSERT_AUTHORS, UPSERT_PUBLISHERS, UPSERT_BOOKS);

        report.finish();

        return report;

    }

    /** Owns the rejected file and the batch, so closing it closes both. */
    private static final class RowImporter implements AutoCloseable {

        private final FileReport        report;
        private final NameDirectory     authors;
        private final NameDirectory     publishers;
        private final RejectedRowWriter rejected;
        private final BatchInsert       bookInsert;
        private final Set<String>       importedIsbns = new HashSet<>();

        private RowImporter(Connection connection, Path rejectedFile, FileReport report, NameDirectory authors,
                            NameDirectory publishers) throws IOException, SQLException {

            this.report     = report;
            this.authors    = authors;
            this.publishers = publishers;
            this.rejected   = new RejectedRowWriter(rejectedFile, report, BookColumn.values());
            this.bookInsert = BatchInsert.open(connection, INSERT_BOOK);

        }

        private void finish() throws SQLException {
            bookInsert.finish();
        }

        @Override
        public void close() throws IOException, SQLException {
            try (rejected; bookInsert) {
                // the two resources are closed by try-with-resources
            }
        }

        /** Checks the row, then adds it to the batch of the staging table, or rejects it. */
        private void importRow(CsvRow row) throws IOException, SQLException {

            report.rowRead();

            if (row.malformed()) {
                rejected.reject(row, RejectReason.MALFORMED_ROW, null);
                return;
            }

            for (BookColumn column : REQUIRED_COLUMNS) {
                if (row.get(column).isBlank()) {
                    rejected.reject(row, RejectReason.EMPTY_COLUMN, column);
                    return;
                }
            }

            Optional<String> isbn = IsbnNormalizer.normalize(row.get(BookColumn.ISBN));

            if (isbn.isEmpty()) {
                rejected.reject(row, RejectReason.INVALID_ISBN, BookColumn.ISBN);
                return;
            }

            List<String> urls = new ArrayList<>();

            for (BookColumn column : URL_COLUMNS) {

                Optional<String> url = BookValues.parseUrl(row.get(column));

                if (url.isEmpty()) {
                    rejected.reject(row, RejectReason.INVALID_URL, column);
                    return;
                }

                urls.add(url.get());

            }

            String title = TextCleaner.clean(row.get(BookColumn.TITLE));

            if (title.isEmpty()) {
                rejected.reject(row, RejectReason.EMPTY_COLUMN, BookColumn.TITLE);
                return;
            }

            Optional<NameValue> author = authors.parse(row.get(BookColumn.AUTHOR));

            if (author.isEmpty()) {
                rejected.reject(row, RejectReason.EMPTY_COLUMN, BookColumn.AUTHOR);
                return;
            }

            Optional<NameValue> publisher = publishers.parse(row.get(BookColumn.PUBLISHER));

            if (publisher.isEmpty()) {
                rejected.reject(row, RejectReason.EMPTY_COLUMN, BookColumn.PUBLISHER);
                return;
            }

            if (!importedIsbns.add(isbn.get())) {
                rejected.reject(row, RejectReason.DUPLICATE_ISBN, BookColumn.ISBN);
                return;
            }

            Integer year = BookValues.parseYear(row.get(BookColumn.YEAR));

            if (year == null) {
                report.valueCorrected(BookColumn.YEAR.csvName() + " -> NULL");
                if (RowLog.LOG.isInfoEnabled()) {
                    RowLog.LOG.info("{} line {}: year {} -> NULL, isbn {}", report.fileName(), row.line(),
                            row.get(BookColumn.YEAR), isbn.get());
                }
            }

            authors.accept(row.get(BookColumn.AUTHOR), author.get());
            publishers.accept(row.get(BookColumn.PUBLISHER), publisher.get());

            bookInsert.row(isbn.get(), title, author.get().name(), publisher.get().name(),
                    year == null ? null : year.toString(), urls.get(0), urls.get(1), urls.get(2));

            report.rowImported();

        }

    }

}
