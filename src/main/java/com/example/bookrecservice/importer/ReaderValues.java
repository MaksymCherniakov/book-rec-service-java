package com.example.bookrecservice.importer;

final class ReaderValues {

    private ReaderValues() {
    }

    /**
     * @return the age, or {@code null} if the age is not an integer from 5 to 100
     */
    static Integer parseAge(String value) {
        return Numbers.parseInRange(value, 5, 100);
    }

    /**
     * @return the user ID, or {@code null} if the value is not an integer greater than 0
     */
    static Integer parseUserId(String value) {
        return Numbers.parseInRange(value, 1, Integer.MAX_VALUE);
    }

}
