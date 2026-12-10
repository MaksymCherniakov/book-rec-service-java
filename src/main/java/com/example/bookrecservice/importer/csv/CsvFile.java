package com.example.bookrecservice.importer.csv;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A file can be read only once: records are streamed, not kept in memory.
 */
public final class CsvFile implements AutoCloseable {

    private static final char ESCAPE = '\\';

    public static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
            .setDelimiter(';')
            .setQuote('"')
            .setEscape(ESCAPE)
            .setIgnoreEmptyLines(false)
            .get();

    private final long                size;
    private final CountingInputStream counting;
    private final CSVParser           parser;
    private final Iterator<CSVRecord> records;
    private final int                 columnCount;
    private long                      previousEndLine;

    private CsvFile(Path path, Charset charset, boolean fixDoubleEncoding, CsvColumn[] columns) throws IOException {

        this.size     = Files.size(path);
        this.counting = new CountingInputStream(Files.newInputStream(path));

        InputStream bytes = new BufferedInputStream(counting);

        if (fixDoubleEncoding) {
            bytes = new DoubleEncodingFixInputStream(bytes);
        }

        // InputStreamReader replaces the bytes that cannot be decoded with U+FFFD
        this.parser  = FORMAT.parse(new InputStreamReader(bytes, charset));
        this.records = parser.iterator();

        if (!records.hasNext()) {
            parser.close();
            throw new IOException("File %s has no header row".formatted(path));
        }

        List<String> header = records.next().toList();

        List<String> expectedHeader = new ArrayList<>();

        for (CsvColumn column : columns) {
            expectedHeader.add(column.csvName());
        }

        if (!header.equals(expectedHeader)) {
            parser.close();
            throw new IOException("File %s has header %s, expected %s".formatted(path, header, expectedHeader));
        }

        this.columnCount     = columns.length;
        this.previousEndLine = parser.getCurrentLineNumber();
    }

    public static CsvFile openBooks(Path path) throws IOException {
        return new CsvFile(path, StandardCharsets.UTF_8, true, BookColumn.values());
    }

    public static CsvFile openReaders(Path path) throws IOException {
        return new CsvFile(path, StandardCharsets.ISO_8859_1, false, ReaderColumn.values());
    }

    public static CsvFile openRatings(Path path) throws IOException {
        return new CsvFile(path, StandardCharsets.ISO_8859_1, false, RatingColumn.values());
    }

    /** Reads the rest of the file and returns the number of rows in it. */
    public long countRows() {

        long rows = 0;

        while (hasNext()) {
            next();
            rows++;
        }

        return rows;

    }

    public int percentRead() {

        if (size == 0) {
            return 100;
        }

        return (int) (counting.bytesRead() * 100 / size);

    }

    public boolean hasNext() {
        return records.hasNext();
    }

    public CsvRow next() {

        CSVRecord csvRecord = records.next();

        long startLine = previousEndLine + 1;

        previousEndLine = parser.getCurrentLineNumber();

        return new CsvRow(startLine, csvRecord.toList(), csvRecord.size() != columnCount);

    }

    @Override
    public void close() throws IOException {
        parser.close();
    }

}
