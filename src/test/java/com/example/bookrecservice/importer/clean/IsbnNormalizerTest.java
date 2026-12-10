package com.example.bookrecservice.importer.clean;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IsbnNormalizerTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "096788330x   | 096788330X",
            "0486404242\t | 0486404242",
            "\"0094749809 | 0094749809",
            "#069580216X  | 069580216X",
            "B00009ANY9   | B00009ANY9",
            "b00009any9   | B00009ANY9"
    })
    void normalize_shouldReturnIsbn_whenValueIsValidAfterCleaning(String value, String expected) {
        assertEquals(Optional.of(expected), IsbnNormalizer.normalize(value));
    }

    @ParameterizedTest
    @ValueSource(strings = {"3518365479<90", "LÜBBE01720/2", "", "12345", "12345678901", "X123456789"})
    void normalize_shouldReturnEmpty_whenValueIsNotIsbn10AndNotAsin(String value) {
        assertEquals(Optional.empty(), IsbnNormalizer.normalize(value));
    }

}
