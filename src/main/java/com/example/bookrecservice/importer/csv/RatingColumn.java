package com.example.bookrecservice.importer.csv;

public enum RatingColumn implements CsvColumn {

    USER_ID("User-ID"),
    ISBN("ISBN"),
    RATING("Book-Rating");

    private final String csvName;

    RatingColumn(String csvName) {
        this.csvName = csvName;
    }

    @Override
    public String csvName() {
        return csvName;
    }

}
