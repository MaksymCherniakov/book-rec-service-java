package com.example.bookrecservice.importer;

import com.example.bookrecservice.config.ImportProperties;
import com.example.bookrecservice.importer.csv.CsvFile;
import com.example.bookrecservice.importer.db.StaleRows;
import com.example.bookrecservice.importer.report.FileReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Imports the three files in one transaction: books, then readers, then ratings, then deletes the rows that are not in
 * the files. If anything fails, the transaction is rolled back and the database stays as it was.
 */
@Component
class DatasetImporter {

    private static final Logger LOG = LoggerFactory.getLogger(DatasetImporter.class);

    /** The number of files in the import: books, users, ratings. */
    static final int FILE_COUNT = 3;

    private static final String BOOKS_FILE   = "books.csv";
    private static final String USERS_FILE   = "users.csv";
    private static final String RATINGS_FILE = "ratings.csv";

    private final ImportProperties properties;
    private final DataSource       dataSource;
    private final BookImporter     bookImporter;
    private final ReaderImporter   readerImporter;
    private final RatingImporter   ratingImporter;
    private final StaleRows        staleRows;

    DatasetImporter(ImportProperties properties, DataSource dataSource, BookImporter bookImporter,
                    ReaderImporter readerImporter, RatingImporter ratingImporter, StaleRows staleRows) {
        this.properties     = properties;
        this.dataSource     = dataSource;
        this.bookImporter   = bookImporter;
        this.readerImporter = readerImporter;
        this.ratingImporter = ratingImporter;
        this.staleRows      = staleRows;
    }

    /**
     * @return the report of each file: books, users, ratings
     */
    @Transactional(rollbackFor = Exception.class)
    List<FileReport> importAll() throws IOException, SQLException {

        Instant start = Instant.now();

        Path booksFile   = properties.inputDir().resolve(BOOKS_FILE);
        Path usersFile   = properties.inputDir().resolve(USERS_FILE);
        Path ratingsFile = properties.inputDir().resolve(RATINGS_FILE);

        checkFilesExist(booksFile, usersFile, ratingsFile);
        checkHeaders(booksFile, usersFile, ratingsFile);

        Connection connection = DataSourceUtils.getConnection(dataSource);

        try {

            List<FileReport> reports = new ArrayList<>();

            Instant phaseStart = Instant.now();
            reports.add(
                bookImporter.importBooks(connection, booksFile, rejectedFile(BOOKS_FILE))
            );
            logTime(BOOKS_FILE, phaseStart);

            phaseStart = Instant.now();
            reports.add(
                readerImporter.importReaders(connection, usersFile, rejectedFile(USERS_FILE))
            );
            logTime(USERS_FILE, phaseStart);

            phaseStart = Instant.now();
            reports.add(
                ratingImporter.importRatings(connection, ratingsFile, rejectedFile(RATINGS_FILE))
            );
            logTime(RATINGS_FILE, phaseStart);

            phaseStart = Instant.now();
            staleRows.delete(connection);
            logTime("rows that are not in the files, deleted", phaseStart);

            logTime("import", start);

            return reports;

        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }

    }

    private Path rejectedFile(String inputFileName) {
        return properties.rejectedDir().resolve("rejected-" + inputFileName);
    }

    private static void checkFilesExist(Path... files) {

        for (Path file : files) {
            if (!Files.isRegularFile(file)) {
                throw new IllegalStateException("Import not started, file not found: " + file);
            }
        }

    }

    /** The headers are checked before the first write, so a wrong file does not start the import. */
    private static void checkHeaders(Path booksFile, Path usersFile, Path ratingsFile) throws IOException {

        CsvFile.openBooks(booksFile).close();
        CsvFile.openReaders(usersFile).close();
        CsvFile.openRatings(ratingsFile).close();

    }

    private static void logTime(String what, Instant start) {

        Instant end = Instant.now();

        if (LOG.isInfoEnabled()) {
            LOG.info("{}: started {}, finished {}, {} s", what, start, end,
                    Duration.between(start, end).toSeconds());
        }

    }

}
