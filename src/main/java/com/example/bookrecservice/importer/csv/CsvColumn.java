package com.example.bookrecservice.importer.csv;

/**
 * A column of a dataset file. The position of the column in the file is {@link #ordinal()}, so the constants of an
 * enum go in the same order as the columns.
 */
public interface CsvColumn {

    String csvName();

    int ordinal();

}
