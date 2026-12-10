package com.example.bookrecservice.importer.csv;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SuppressWarnings("FieldCanBeLocal")
class CsvFileTest {

    @TempDir
    private Path directory;

    // a quoted value with ";" and an escaped quote, a record with one column less than the header, an empty line,
    // and a record that continues on the next line
    private final String readersText = String.join("\r\n",
            "\"User-ID\";\"Location\";\"Age\"",
            "\"1\";\"a; \\\"b\\\"\";NULL",
            "\"2\";\"short row\"",
            "",
            "\"3\";\"cernusco s",
            ", milan, italy\";\"30\"",
            "\"4\";\"last\";\"40\"");

    private final byte[] latin1Bytes = "\"User-ID\";\"Location\";\"Age\"\r\n\"1\";\"fryslân\";NULL\r\n"
            .getBytes(StandardCharsets.ISO_8859_1);

    // the title has the broken double encoding C3 3F C2 B6, the author has a byte that is not UTF-8 (FF)
    private final byte[] booksBytes = concat(
            ("\"ISBN\";\"Book-Title\";\"Book-Author\";\"Year-Of-Publication\";\"Publisher\";\"Image-URL-S\";"
                    + "\"Image-URL-M\";\"Image-URL-L\"\r\n\"0000000000\";\"Der K").getBytes(StandardCharsets.UTF_8),
            new byte[]{(byte) 0xC3, 0x3F, (byte) 0xC2, (byte) 0xB6},
            "nig\";\"Bad ".getBytes(StandardCharsets.UTF_8),
            new byte[]{(byte) 0xFF},
            "\";\"2000\";\"Publisher\";\"http://s\";\"http://m\";\"http://l\"\r\n".getBytes(StandardCharsets.UTF_8));

    private final String ratingsText = "\"User-ID\";\"ISBN\";\"Book-Rating\"\r\n\"276725\";\"034545104X\";\"7\"\r\n";

    private final String swappedHeaderText = "\"User-ID\";\"Age\";\"Location\"\r\n\"1\";\"30\";\"austin\"\r\n";

    private final String lowerCaseHeaderText = "\"user-id\";\"location\";\"age\"\r\n\"1\";\"austin\";\"30\"\r\n";

    private Path readersFile;
    private Path latin1File;
    private Path booksFile;
    private Path ratingsFile;
    private Path swappedHeaderFile;
    private Path lowerCaseHeaderFile;
    private Path emptyFile;

    @BeforeEach
    void writeFiles() throws IOException {
        readersFile         = Files.writeString(directory.resolve("users.csv"), readersText, StandardCharsets.ISO_8859_1);
        latin1File          = Files.write(directory.resolve("latin1.csv"), latin1Bytes);
        booksFile           = Files.write(directory.resolve("books.csv"), booksBytes);
        ratingsFile         = Files.writeString(directory.resolve("ratings.csv"), ratingsText);
        swappedHeaderFile   = Files.writeString(directory.resolve("swapped.csv"), swappedHeaderText);
        lowerCaseHeaderFile = Files.writeString(directory.resolve("lower.csv"), lowerCaseHeaderText);
        emptyFile           = Files.write(directory.resolve("empty.csv"), new byte[0]);
    }

    @Test
    void next_shouldReturnValuesWithoutQuotes_whenValueHasSeparatorAndEscapedQuote() throws IOException {

        List<CsvRow> rows = readAll(CsvFile.openReaders(readersFile));

        assertEquals(List.of("1", "a; \"b\"", "NULL"), rows.getFirst().values());
        assertFalse(rows.getFirst().malformed());

    }

    @Test
    void next_shouldMarkRowMalformed_whenColumnCountIsNotTheSameAsInHeader() throws IOException {

        List<CsvRow> rows = readAll(CsvFile.openReaders(readersFile));

        assertTrue(rows.get(1).malformed());

    }

    @Test
    void next_shouldReturnEmptyLineAsMalformedRow_whenFileHasEmptyLine() throws IOException {

        List<CsvRow> rows = readAll(CsvFile.openReaders(readersFile));

        assertTrue(rows.get(2).malformed());
        assertEquals(List.of(""), rows.get(2).values());

    }

    @Test
    void next_shouldKeepLineBreakInValue_whenValueContinuesOnNextLine() throws IOException {

        List<CsvRow> rows = readAll(CsvFile.openReaders(readersFile));

        assertEquals("cernusco s\r\n, milan, italy", rows.get(3).get(ReaderColumn.LOCATION));

    }

    @Test
    void next_shouldReturnLineWhereRecordStarts_whenRecordsHaveSeveralLines() throws IOException {

        List<CsvRow> rows = readAll(CsvFile.openReaders(readersFile));

        List<Long> lines = new ArrayList<>();
        for (CsvRow row : rows) {
            lines.add(row.line());
        }
        // header is line 1, the empty line is line 4, the two-line record starts on line 5, the next one on line 7
        assertEquals(List.of(2L, 3L, 4L, 5L, 7L), lines);

    }

    @Test
    void openReaders_shouldDecodeAsIso88591_whenFileHasNonAsciiLetters() throws IOException {

        List<CsvRow> rows = readAll(CsvFile.openReaders(latin1File));

        assertEquals("fryslân", rows.getFirst().get(ReaderColumn.LOCATION));

    }

    @Test
    void openBooks_shouldFixDoubleEncoding_whenTitleHasBrokenSequence() throws IOException {

        List<CsvRow> rows = readAll(CsvFile.openBooks(booksFile));

        assertEquals("Der König", rows.getFirst().get(BookColumn.TITLE));

    }

    @Test
    void openBooks_shouldReplaceUndecodableByteWithReplacementCharacter_whenByteIsNotUtf8() throws IOException {

        List<CsvRow> rows = readAll(CsvFile.openBooks(booksFile));

        assertEquals("Bad �", rows.getFirst().get(BookColumn.AUTHOR));

    }

    @Test
    void openRatings_shouldReadRows_whenHeaderMatchesColumns() throws IOException {

        List<CsvRow> rows = readAll(CsvFile.openRatings(ratingsFile));

        assertEquals("034545104X", rows.getFirst().get(RatingColumn.ISBN));
        assertEquals("7", rows.getFirst().get(RatingColumn.RATING));

    }

    @Test
    void percentRead_shouldBe100_whenAllRowsAreRead() throws IOException {

        try (CsvFile file = CsvFile.openReaders(readersFile)) {
            while (file.hasNext()) {
                file.next();
            }

            assertEquals(100, file.percentRead());
        }

    }

    @Test
    void openReaders_shouldThrowIoException_whenFileHasNoHeader() {
        assertThrows(IOException.class, () -> openAndClose(emptyFile));
    }

    @Test
    void openReaders_shouldThrowIoException_whenColumnsAreInDifferentOrder() {
        assertThrows(IOException.class, () -> openAndClose(swappedHeaderFile));
    }

    @Test
    void openReaders_shouldThrowIoException_whenColumnNamesHaveDifferentCase() {
        assertThrows(IOException.class, () -> openAndClose(lowerCaseHeaderFile));
    }

    private static void openAndClose(Path path) throws IOException {
        CsvFile.openReaders(path).close();
    }

    private static List<CsvRow> readAll(CsvFile file) throws IOException {

        List<CsvRow> rows = new ArrayList<>();
        try (file) {
            while (file.hasNext()) {
                rows.add(file.next());
            }
        }

        return rows;
    }

    private static byte[] concat(byte[]... parts) {

        int length = 0;

        for (byte[] part : parts) {
            length += part.length;
        }

        byte[] result = new byte[length];
        int    offset = 0;

        for (byte[] part : parts) {
            System.arraycopy(part, 0, result, offset, part.length);
            offset += part.length;
        }

        return result;

    }

}
