package com.example.bookrecservice.importer.csv;

import java.util.List;

/**
 * @param line      line number in the file where the record starts (the header is line 1)
 * @param values    column values as they are in the file, without quotes and escapes
 * @param malformed {@code true} if the number of columns is not the same as in the header
 */
public record CsvRow(long line, List<String> values, boolean malformed) {

    public String get(CsvColumn column) {
        return values.get(column.ordinal());
    }

}
