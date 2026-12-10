package com.example.bookrecservice.importer.clean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class LocationParserTest {

    private final LocationParser parser = new LocationParser();

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "'austin, texas, usa'                  | 'austin,texas,usa'                   | false",
            "'Austin, TEXAS, USA'                  | 'austin,texas,usa'                   | false",
            "'ferrol / spain, alabama, spain'      | 'ferrol,spain,alabama'               | false",
            "'toronto/newmarket, ontario, canada'  | 'toronto,newmarket,ontario,canada'   | false",
            "'barcelona, barcelona, spain'         | 'barcelona,spain'                    | false",
            "'weston, ,'                           | 'weston'                             | true",
            "'berlin, n/a, germany'                | 'berlin,germany'                     | true",
            "'a, texas, usa'                       | 'texas,usa'                          | true",
            "'paris/na'                            | 'paris'                              | true",
            "'75300, paris, ***'                   | 'paris'                              | true",
            "'n/a, , ***'                          | ''                                   | true",
            "'a, b'                                | ''                                   | true",
            "''                                    | ''                                   | true"
    })
    void parse_shouldReturnTagsAndDroppedFlag_whenLocationHasSeveralParts(
            String location, String expectedTags, boolean expectedPartDropped) {

        LocationTags result = parser.parse(location);

        Set<String> tags = expectedTags.isEmpty() ? Set.of() : Set.of(expectedTags.split(","));

        assertEquals(tags, result.tags());
        assertEquals(expectedPartDropped, result.partDropped());

    }

    @Test
    void parse_shouldDecodeEntityAndRemoveSymbolsAtTheEnds_whenPartHasThem() {

        LocationTags result = parser.parse("&#322;ód&#378;., \"poland\" ,  new\u00A0york  ");

        assertEquals(Set.of("łódź", "poland", "new york"), result.tags());

    }

    @Test
    void parse_shouldReturnSameResult_whenSameLocationComesAgain() {

        LocationTags first  = parser.parse("london, england");
        LocationTags second = parser.parse("london, england");

        assertSame(first, second);

    }

}
