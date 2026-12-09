package com.example.bookrecservice.importer;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.QuoteMode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes the rejected rows of one file: UTF-8, separator {@code ;}, all values in quotes. The file is overwritten.
 */
final class RejectedRowWriter implements AutoCloseable {

    private static final CSVFormat FORMAT = CsvFile.FORMAT.builder().setQuoteMode(QuoteMode.ALL).get();

    private final CSVPrinter printer;

    RejectedRowWriter(Path file) throws IOException {

        Files.createDirectories(file.toAbsolutePath().getParent());

        this.printer = new CSVPrinter(Files.newBufferedWriter(file, StandardCharsets.UTF_8), FORMAT);

        printer.printRecord("line", "reason", "column", "value", "raw");

    }

    /**
     * @param column the column that caused the rejection, {@code null} if it is the whole row
     * @param value  the value of that column, {@code null} if it is the whole row
     */
    void write(CsvRow row, RejectReason reason, CsvColumn column, String value) throws IOException {
        printer.printRecord(row.line(), reason.text(), column == null ? "" : column.csvName(),
                value == null ? "" : value, FORMAT.format(row.values().toArray()));
    }

    @Override
    public void close() throws IOException {
        printer.close();
    }

}
