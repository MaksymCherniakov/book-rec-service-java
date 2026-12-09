package com.example.bookrecservice.importer;

enum ReaderColumn implements CsvColumn {

    USER_ID("User-ID"),
    LOCATION("Location"),
    AGE("Age");

    private final String csvName;

    ReaderColumn(String csvName) {
        this.csvName = csvName;
    }

    @Override
    public String csvName() {
        return csvName;
    }

}
