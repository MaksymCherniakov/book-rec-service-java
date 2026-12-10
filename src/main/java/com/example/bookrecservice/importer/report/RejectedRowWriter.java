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
import java.util.ArrayList;
import java.util.List;

/**
 * Rejects the rows of one file: writes the row to the rejected file (the columns of the input file and the column
 * {@code Error}; UTF-8, separator {@code ;}, all values in quotes, the file is overwritten), counts it in the report and
 * logs it.
 */
public final class RejectedRowWriter implements AutoCloseable {

    private static final CSVFormat FORMAT = CsvFile.FORMAT.builder().setQuoteMode(QuoteMode.ALL).get();

    private static final String ERROR_COLUMN = "Error";

    private final FileReport report;
    private final CSVPrinter printer;

    /**
     * @param columns the columns of the input file, they are the first columns of the rejected file
     */
    public RejectedRowWriter(Path file, FileReport report, CsvColumn[] columns) throws IOException {

        Files.createDirectories(file.toAbsolutePath().getParent());

        this.report  = report;
        this.printer = new CSVPrinter(Files.newBufferedWriter(file, StandardCharsets.UTF_8), FORMAT);

        List<String> header = new ArrayList<>();

        for (CsvColumn column : columns) {
            header.add(column.csvName());
        }

        header.add(ERROR_COLUMN);

        printer.printRecord(header);

    }

    /**
     * @param column the column that caused the rejection, {@code null} if it is the whole row
     */
    public void reject(CsvRow row, RejectReason reason, CsvColumn column) throws IOException {

        String value = column == null ? "" : row.get(column);

        List<String> record = new ArrayList<>(row.values());

        record.add(errorText(row, reason, column, value));

        printer.printRecord(record);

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

    private static String errorText(CsvRow row, RejectReason reason, CsvColumn column, String value) {

        if (column == null) {
            return "%s: %s (line %d)".formatted(reason.text(), reason.description(), row.line());
        }

        return "%s: %s (line %d, column %s, value '%s')".formatted(reason.text(), reason.description(), row.line(),
                column.csvName(), value);

    }

    @Override
    public void close() throws IOException {
        printer.close();
    }

}
