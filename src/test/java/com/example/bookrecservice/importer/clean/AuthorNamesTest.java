package com.example.bookrecservice.importer.clean;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthorNamesTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "C.S. Lewis        | C. S. Lewis",
            "C S Lewis         | C. S. Lewis",
            "c s lewis         | C. S. lewis",
            "J.K. Rowling      | J. K. Rowling",
            "C. S. Lewis       | C. S. Lewis",
            "Stan Berenstain   | Stan Berenstain"
    })
    void formatInitials_shouldWriteInitialsWithDotAndSpace_whenNameHasInitials(String name, String expected) {
        assertEquals(expected, AuthorNames.formatInitials(name));
    }

}
