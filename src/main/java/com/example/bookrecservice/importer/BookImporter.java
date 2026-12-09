package com.example.bookrecservice.importer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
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
class BookImporter {

    private static final Logger LOG = LoggerFactory.getLogger(BookImporter.class);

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

    FileReport importBooks(Connection connection, Path inputFile, Path rejectedFile) throws IOException, SQLException {

        prepareStagingTables(connection);

        FileReport    report     = new FileReport(inputFile.getFileName().toString());
        NameDirectory authors    = NameDirectory.authors();
        NameDirectory publishers = NameDirectory.publishers();

        try (CsvFile file = CsvFile.openBooks(inputFile);
             RejectedRowWriter rejected = new RejectedRowWriter(rejectedFile);
             BatchInsert bookInsert = BatchInsert.open(connection, INSERT_BOOK)) {

            RowImporter rowImporter = new RowImporter(report, rejected, bookInsert, authors, publishers);
            ProgressLog progress    = new ProgressLog(report);

            while (file.hasNext()) {
                rowImporter.importRow(file.next());
                progress.update(file.percentRead());
            }

            bookInsert.finish();

        }

        insertNames(connection, INSERT_AUTHOR, authors.entries());
        insertNames(connection, INSERT_PUBLISHER, publishers.entries());

        moveToTables(connection);

        LOG.info(report.summary());

        return report;

    }

    private static void prepareStagingTables(Connection connection) throws SQLException {

        try (Statement statement = connection.createStatement()) {

            statement.execute(CREATE_STAGING_AUTHOR);
            statement.execute(CREATE_STAGING_PUBLISHER);
            statement.execute(CREATE_STAGING_BOOK);
            statement.execute(TRUNCATE_STAGING_TABLES);

        }

    }

    private static void insertNames(Connection connection, String insertSql, Set<NameValue> names) throws SQLException {

        try (BatchInsert insert = BatchInsert.open(connection, insertSql)) {

            for (NameValue name : names) {
                insert.row(name.name());
            }

            insert.finish();

        }

    }

    /** Adds new authors, publishers and books and updates the changed ones. */
    private static void moveToTables(Connection connection) throws SQLException {

        try (Statement statement = connection.createStatement()) {

            statement.execute(ANALYZE_STAGING_AUTHOR);
            statement.execute(ANALYZE_STAGING_PUBLISHER);
            statement.execute(ANALYZE_STAGING_BOOK);

            statement.execute(UPSERT_AUTHORS);
            statement.execute(UPSERT_PUBLISHERS);
            statement.execute(UPSERT_BOOKS);

        }

    }

    private static final class RowImporter {

        private final FileReport        report;
        private final RejectedRowWriter rejected;
        private final BatchInsert       bookInsert;
        private final NameDirectory     authors;
        private final NameDirectory     publishers;
        private final Set<String>       importedIsbns = new HashSet<>();

        private RowImporter(FileReport report, RejectedRowWriter rejected, BatchInsert bookInsert,
                             NameDirectory authors, NameDirectory publishers) {
            this.report     = report;
            this.rejected   = rejected;
            this.bookInsert = bookInsert;
            this.authors    = authors;
            this.publishers = publishers;
        }

        /** Checks the row, then adds it to the batch of the staging table, or rejects it. */
        private void importRow(CsvRow row) throws IOException, SQLException {

            report.rowRead();

            if (row.malformed()) {
                reject(row, RejectReason.MALFORMED_ROW, null);
                return;
            }

            for (BookColumn column : REQUIRED_COLUMNS) {
                if (row.get(column).isBlank()) {
                    reject(row, RejectReason.EMPTY_COLUMN, column);
                    return;
                }
            }

            Optional<String> isbn = IsbnNormalizer.normalize(row.get(BookColumn.ISBN));

            if (isbn.isEmpty()) {
                reject(row, RejectReason.INVALID_ISBN, BookColumn.ISBN);
                return;
            }

            List<String> urls = new ArrayList<>();

            for (BookColumn column : URL_COLUMNS) {

                Optional<String> url = BookValues.parseUrl(row.get(column));

                if (url.isEmpty()) {
                    reject(row, RejectReason.INVALID_URL, column);
                    return;
                }

                urls.add(url.get());

            }

            String title = TextCleaner.clean(row.get(BookColumn.TITLE));

            if (title.isEmpty()) {
                reject(row, RejectReason.EMPTY_COLUMN, BookColumn.TITLE);
                return;
            }

            Optional<NameValue> author = authors.parse(row.get(BookColumn.AUTHOR));

            if (author.isEmpty()) {
                reject(row, RejectReason.EMPTY_COLUMN, BookColumn.AUTHOR);
                return;
            }

            Optional<NameValue> publisher = publishers.parse(row.get(BookColumn.PUBLISHER));

            if (publisher.isEmpty()) {
                reject(row, RejectReason.EMPTY_COLUMN, BookColumn.PUBLISHER);
                return;
            }

            if (!importedIsbns.add(isbn.get())) {
                reject(row, RejectReason.DUPLICATE_ISBN, BookColumn.ISBN);
                return;
            }

            Integer year = BookValues.parseYear(row.get(BookColumn.YEAR));

            if (year == null) {
                report.valueCorrected(BookColumn.YEAR.csvName() + " -> NULL");
                LOG.info("{} line {}: year {} -> NULL, isbn {}", report.fileName(), row.line(),
                        row.get(BookColumn.YEAR), isbn.get());
            }

            authors.accept(row.get(BookColumn.AUTHOR), author.get());
            publishers.accept(row.get(BookColumn.PUBLISHER), publisher.get());

            bookInsert.row(isbn.get(), title, author.get().name(), publisher.get().name(),
                    year == null ? null : year.toString(), urls.get(0), urls.get(1), urls.get(2));

            report.rowImported();

        }

        private void reject(CsvRow row, RejectReason reason, BookColumn column) throws IOException {

            rejected.write(row, reason, column, column == null ? null : row.get(column));

            report.rowRejected(reason);

            if (column == null) {
                LOG.error("{} line {}: {}", report.fileName(), row.line(), reason.text());
            } else {
                LOG.error("{} line {}: {}, column {}, value '{}'", report.fileName(), row.line(), reason.text(),
                        column.csvName(), row.get(column));
            }

        }

    }

}
