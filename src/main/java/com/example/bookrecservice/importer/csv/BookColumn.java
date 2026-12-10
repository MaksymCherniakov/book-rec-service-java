package com.example.bookrecservice.importer.csv;

public enum BookColumn implements CsvColumn {

    ISBN("ISBN"),
    TITLE("Book-Title"),
    AUTHOR("Book-Author"),
    YEAR("Year-Of-Publication"),
    PUBLISHER("Publisher"),
    IMAGE_SMALL("Image-URL-S"),
    IMAGE_MEDIUM("Image-URL-M"),
    IMAGE_LARGE("Image-URL-L");

    private final String csvName;

    BookColumn(String csvName) {
        this.csvName = csvName;
    }

    @Override
    public String csvName() {
        return csvName;
    }

}
