package com.example.bookrecservice.api.service;

import com.example.bookrecservice.api.dto.ParameterError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SearchLocationParserTest {

    private final List<ParameterError> errors = new ArrayList<>();

    private final String locationWithMoreTagsThanAllowed = "aa,bb,cc,dd,ee,ff,gg,hh,ii,jj,kk";

    @Test
    void parse_shouldLowerCaseAndTrimTags_whenLocationHasSpacesAndUpperCase() {

        assertEquals(List.of("austin", "texas"), SearchLocationParser.parse(" Austin,  TEXAS ", errors));
        assertEquals(List.of(), errors);

    }

    @Test
    void parse_shouldSplitPartBySlash_whenPartHasSeveralNames() {

        assertEquals(List.of("ferrol", "spain"), SearchLocationParser.parse("Ferrol/Spain", errors));

    }

    @Test
    void parse_shouldDropPlaceholderPiece_whenOnlyPartOfSlashPartIsPlaceholder() {

        assertEquals(List.of("paris"), SearchLocationParser.parse("paris/na", errors));
        assertEquals(List.of(), errors);

    }

    @Test
    void parse_shouldRemoveDuplicates_whenTagIsRepeated() {

        assertEquals(List.of("austin", "texas"), SearchLocationParser.parse("austin,TEXAS,Austin", errors));

    }

    @Test
    void parse_shouldDecodeHtmlEntitiesOnce_whenLocationHasEntities() {

        assertEquals(List.of("são paulo"), SearchLocationParser.parse("s&atilde;o&nbsp;paulo", errors));

    }

    @ParameterizedTest
    @ValueSource(strings = {"", "austin,,texas", "n/a", "75300", "***", "a,texas", "a", "austin,unknown"})
    void parse_shouldAddError_whenLocationHasInvalidPart(String location) {

        assertEquals(List.of(), SearchLocationParser.parse(location, errors));
        assertEquals(1, errors.size());
        assertEquals("location", errors.getFirst().parameter());

    }

    @Test
    void parse_shouldAddError_whenThereAreMoreThanTenTags() {

        assertEquals(List.of(), SearchLocationParser.parse(locationWithMoreTagsThanAllowed, errors));
        assertEquals(List.of(new ParameterError("location", "must have at most 10 different tags")), errors);

    }

}
