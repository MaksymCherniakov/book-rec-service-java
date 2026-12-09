package com.example.bookrecservice.importer;

enum RejectReason {

    MALFORMED_ROW("malformed row"),
    EMPTY_COLUMN("empty column"),
    INVALID_ISBN("invalid isbn"),
    DUPLICATE_ISBN("duplicate isbn"),
    INVALID_URL("invalid url"),
    INVALID_USER_ID("invalid user id"),
    DUPLICATE_USER_ID("duplicate user id"),
    NO_TAGS("no tags"),
    UNKNOWN_USER("unknown user"),
    UNKNOWN_ISBN("unknown isbn"),
    INVALID_RATING("invalid rating"),
    DUPLICATE_RATING("duplicate rating");

    private final String text;

    RejectReason(String text) {
        this.text = text;
    }

    String text() {
        return text;
    }

}
