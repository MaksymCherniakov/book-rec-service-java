package com.example.bookrecservice.importer.clean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RatingValuesTest {

    @Test
    void parseRating_shouldReturnRating_whenRatingIsFromZeroToTen() {

        assertEquals(0, RatingValues.parseRating("0"));
        assertEquals(10, RatingValues.parseRating(" 10 "));

    }

    @ParameterizedTest
    @ValueSource(strings = {"", "-1", "11", "five", "7.5"})
    void parseRating_shouldReturnNull_whenRatingIsNotFromZeroToTen(String value) {
        assertNull(RatingValues.parseRating(value));
    }

}
