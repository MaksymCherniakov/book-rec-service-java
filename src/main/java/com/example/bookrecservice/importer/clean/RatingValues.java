package com.example.bookrecservice.importer.clean;

public final class RatingValues {

    private RatingValues() {
    }

    /**
     * @return the rating, or {@code null} if the value is not an integer from 0 to 10
     */
    public static Integer parseRating(String value) {
        return Numbers.parseInRange(value, 0, 10);
    }

}
