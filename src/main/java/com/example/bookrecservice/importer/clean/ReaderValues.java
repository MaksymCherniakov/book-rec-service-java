package com.example.bookrecservice.importer.clean;

import com.example.bookrecservice.model.DataConstraints;

public final class ReaderValues {

    private ReaderValues() {
    }

    /**
     * @return the age, or {@code null} if the age is not an integer from 5 to 100
     */
    public static Integer parseAge(String value) {
        return Numbers.parseInRange(value, DataConstraints.READER_AGE_MIN, DataConstraints.READER_AGE_MAX);
    }

    /**
     * @return the user ID, or {@code null} if the value is not an integer greater than 0
     */
    public static Integer parseUserId(String value) {
        return Numbers.parseInRange(value, 1, Integer.MAX_VALUE);
    }

}
