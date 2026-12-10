package com.example.bookrecservice.importer.clean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BookValuesTest {

    @Test
    void parseYear_shouldReturnYear_whenYearIsInRangeWithSpaces() {

        assertEquals(1450, BookValues.parseYear(" 1450 "));
        assertEquals(2005, BookValues.parseYear("2005"));

    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0", "1449", "2006", "2030", "nineteen", "19.72"})
    void parseYear_shouldReturnNull_whenYearIsUnknown(String value) {
        assertNull(BookValues.parseYear(value));
    }

    @Test
    void parseUrl_shouldReturnTrimmedUrl_whenUrlStartsWithHttp() {

        assertEquals(Optional.of("http://images.example/a.jpg"), BookValues.parseUrl(" http://images.example/a.jpg "));
        assertEquals(Optional.of("https://images.example/b.jpg"), BookValues.parseUrl("https://images.example/b.jpg"));

    }

    @ParameterizedTest
    @ValueSource(strings = {"", "images.example/a.jpg", "ftp://images.example/a.jpg", "HTTP://images.example/a.jpg"})
    void parseUrl_shouldReturnEmpty_whenUrlDoesNotStartWithHttp(String value) {
        assertEquals(Optional.empty(), BookValues.parseUrl(value));
    }

}
