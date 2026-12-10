package com.example.bookrecservice.importer.clean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReaderValuesTest {

    @Test
    void parseAge_shouldReturnAge_whenAgeIsInRange() {

        assertEquals(5, ReaderValues.parseAge("5"));
        assertEquals(100, ReaderValues.parseAge(" 100"));

    }

    @ParameterizedTest
    @ValueSource(strings = {"NULL", "", "0", "4", "101", "244", "-3", "old"})
    void parseAge_shouldReturnNull_whenAgeIsNotValid(String value) {
        assertNull(ReaderValues.parseAge(value));
    }

    @Test
    void parseUserId_shouldReturnId_whenIdIsPositiveInteger() {
        assertEquals(276725, ReaderValues.parseUserId(" 276725"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0", "-1", "abc", "99999999999"})
    void parseUserId_shouldReturnNull_whenIdIsNotPositiveInteger(String value) {
        assertNull(ReaderValues.parseUserId(value));
    }

}
