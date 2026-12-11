package com.example.bookrecservice.importer;

import com.example.bookrecservice.config.ImportProperties;
import com.example.bookrecservice.importer.csv.CsvFile;
import com.example.bookrecservice.importer.db.StaleRows;
import com.example.bookrecservice.importer.report.FileReport;
import com.example.bookrecservice.importer.report.Json;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
    private final Map<String, FileImporter> importers = new LinkedHashMap<>();
    private final StaleRows        staleRows;

    DatasetImporter(ImportProperties properties, DataSource dataSource, BookImporter bookImporter,
                    ReaderImporter readerImporter, RatingImporter ratingImporter, StaleRows staleRows) {
        this.properties = properties;
        this.dataSource = dataSource;
        this.staleRows  = staleRows;

        // the order of the files is the order of the import
        importers.put(BOOKS_FILE, bookImporter);
        importers.put(USERS_FILE, readerImporter);
        importers.put(RATINGS_FILE, ratingImporter);
    }

    /**
     * @return the report of each file: books, users, ratings
     */
    @Transactional(rollbackFor = Exception.class)
    List<FileReport> importAll() throws IOException, SQLException {

        Instant start = Instant.now();

        checkFilesExist();
        checkHeaders();

        Connection connection = DataSourceUtils.getConnection(dataSource);

        try {

            List<FileReport> reports = new ArrayList<>();

            int fileNumber = 0;

            for (Map.Entry<String, FileImporter> entry : importers.entrySet()) {

                String file = entry.getKey();

                fileNumber++;

                logStart(file);

                reports.add(
                    entry.getValue().importFile(connection, inputFile(file), rejectedFile(file), fileNumber)
                );

                logFinish(file, reports.getLast());

            }

            Instant staleStart = Instant.now();
            staleRows.delete(connection);
            logTime("rows that are not in the files, deleted", staleStart);

            logResult(reports, start);

            return reports;

        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }

    }

    private Path inputFile(String fileName) {
        return properties.inputDir().resolve(fileName);
    }

    private Path rejectedFile(String inputFileName) {
        return properties.rejectedDir().resolve("rejected-" + inputFileName);
    }

    private void checkFilesExist() {

        for (String fileName : importers.keySet()) {
            if (!Files.isRegularFile(inputFile(fileName))) {
                throw new IllegalStateException("Import not started, file not found: " + inputFile(fileName));
            }
        }

    }

    /** The headers are checked before the first write, so a wrong file does not start the import. */
    private void checkHeaders() throws IOException {

        CsvFile.openBooks(inputFile(BOOKS_FILE)).close();
        CsvFile.openReaders(inputFile(USERS_FILE)).close();
        CsvFile.openRatings(inputFile(RATINGS_FILE)).close();

    }

    private static void logStart(String file) {
        LOG.info("========== start import {} ==========", file);
    }

    /** Writes the end of the file, then the report of the file. */
    private static void logFinish(String file, FileReport report) {

        LOG.info("========== finish import {} ==========", file);

        if (LOG.isInfoEnabled()) {
            LOG.info(report.summary());
        }

    }

    /** Writes the files that were loaded, the time of each file and the total time as JSON. */
    private static void logResult(List<FileReport> reports, Instant start) {

        Instant end = Instant.now();

        List<Map<String, String>> files = new ArrayList<>();

        for (FileReport report : reports) {

            Map<String, String> file = new LinkedHashMap<>();
            file.put("file", report.fileName());
            file.put("duration", Json.duration(report.duration()));

            files.add(file);

        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("loadedFiles", files);
        result.put("started", start.toString());
        result.put("finished", end.toString());
        result.put("totalDuration", Json.duration(Duration.between(start, end)));

        if (LOG.isInfoEnabled()) {
            LOG.info(Json.pretty(result));
        }

    }

    private static void logTime(String what, Instant start) {

        Instant end = Instant.now();

        if (LOG.isInfoEnabled()) {
            LOG.info("{}: started {}, finished {}, {} s", what, start, end,
                    Duration.between(start, end).toSeconds());
        }

    }

}
