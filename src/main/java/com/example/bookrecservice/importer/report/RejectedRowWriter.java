package com.example.bookrecservice.importer.report;

import com.example.bookrecservice.importer.csv.CsvColumn;
import com.example.bookrecservice.importer.csv.CsvFile;
import com.example.bookrecservice.importer.csv.CsvRow;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.QuoteMode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Rejects the rows of one file: writes the row to the rejected file (UTF-8, separator {@code ;}, all values in
 * quotes, the file is overwritten), counts it in the report and logs it.
 */
public final class RejectedRowWriter implements AutoCloseable {

    private static final CSVFormat FORMAT = CsvFile.FORMAT.builder().setQuoteMode(QuoteMode.ALL).get();

    private final FileReport report;
    private final CSVPrinter printer;

    public RejectedRowWriter(Path file, FileReport report) throws IOException {

        Files.createDirectories(file.toAbsolutePath().getParent());

        this.report  = report;
        this.printer = new CSVPrinter(Files.newBufferedWriter(file, StandardCharsets.UTF_8), FORMAT);

        printer.printRecord("line", "reason", "description", "column", "value", "raw");

    }

    /**
     * @param column the column that caused the rejection, {@code null} if it is the whole row
     */
    public void reject(CsvRow row, RejectReason reason, CsvColumn column) throws IOException {

        String value = column == null ? "" : row.get(column);

        printer.printRecord(row.line(), reason.text(), reason.description(), column == null ? "" : column.csvName(),
                value, FORMAT.format(row.values().toArray()));

        report.rowRejected(reason);

        if (!RowLog.LOG.isErrorEnabled()) {
            return;
        }

        if (column == null) {
            RowLog.LOG.error("{} line {}: {}", report.fileName(), row.line(), reason.text());
        } else {
            RowLog.LOG.error("{} line {}: {}, column {}, value '{}'", report.fileName(), row.line(), reason.text(),
                    column.csvName(), value);
        }

    }

    @Override
    public void close() throws IOException {
        printer.close();
    }

}
