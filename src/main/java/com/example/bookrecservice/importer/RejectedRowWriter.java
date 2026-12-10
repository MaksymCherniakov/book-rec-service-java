package com.example.bookrecservice.importer;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.QuoteMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Rejects the rows of one file: writes the row to the rejected file (UTF-8, separator {@code ;}, all values in
 * quotes, the file is overwritten), counts it in the report and logs it.
 */
final class RejectedRowWriter implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(RejectedRowWriter.class);

    private static final CSVFormat FORMAT = CsvFile.FORMAT.builder().setQuoteMode(QuoteMode.ALL).get();

    private final FileReport report;
    private final CSVPrinter printer;

    RejectedRowWriter(Path file, FileReport report) throws IOException {

        Files.createDirectories(file.toAbsolutePath().getParent());

        this.report  = report;
        this.printer = new CSVPrinter(Files.newBufferedWriter(file, StandardCharsets.UTF_8), FORMAT);

        printer.printRecord("line", "reason", "column", "value", "raw");

    }

    /**
     * @param column the column that caused the rejection, {@code null} if it is the whole row
     */
    void reject(CsvRow row, RejectReason reason, CsvColumn column) throws IOException {

        String value = column == null ? "" : row.get(column);

        printer.printRecord(row.line(), reason.text(), column == null ? "" : column.csvName(), value,
                FORMAT.format(row.values().toArray()));

        report.rowRejected(reason);

        if (!LOG.isErrorEnabled()) {
            return;
        }

        if (column == null) {
            LOG.error("{} line {}: {}", report.fileName(), row.line(), reason.text());
        } else {
            LOG.error("{} line {}: {}, column {}, value '{}'", report.fileName(), row.line(), reason.text(),
                    column.csvName(), value);
        }

    }

    @Override
    public void close() throws IOException {
        printer.close();
    }

}
