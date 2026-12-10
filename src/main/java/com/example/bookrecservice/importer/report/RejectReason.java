package com.example.bookrecservice.importer.report;

public enum RejectReason {

    MALFORMED_ROW("malformed row", "the number of columns is not the same as in the header"),
    EMPTY_COLUMN("empty column", "a required column is empty"),
    INVALID_ISBN("invalid isbn", "the ISBN after normalization is not ISBN-10 and not ASIN"),
    DUPLICATE_ISBN("duplicate isbn", "the ISBN is already imported from an earlier row"),
    INVALID_URL("invalid url", "the image URL does not start with http:// or https://"),
    INVALID_USER_ID("invalid user id", "the User-ID is not an integer greater than 0"),
    DUPLICATE_USER_ID("duplicate user id", "the User-ID is already imported from an earlier row"),
    NO_TAGS("no tags", "no tags are left from Location"),
    UNKNOWN_USER("unknown user", "the reader is not among the imported readers"),
    UNKNOWN_ISBN("unknown isbn", "the book is not among the imported books"),
    INVALID_RATING("invalid rating", "the Book-Rating is not an integer from 0 to 10"),
    DUPLICATE_RATING("duplicate rating", "the rating of this reader for this book is already taken from another row");

    private final String text;
    private final String description;

    RejectReason(String text, String description) {
        this.text        = text;
        this.description = description;
    }

    public String text() {
        return text;
    }

    public String description() {
        return description;
    }

}
