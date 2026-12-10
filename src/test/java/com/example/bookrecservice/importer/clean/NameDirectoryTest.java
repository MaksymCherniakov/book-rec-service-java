package com.example.bookrecservice.importer.clean;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class NameDirectoryTest {

    private final NameDirectory authors    = NameDirectory.authors();
    private final NameDirectory publishers = NameDirectory.publishers();

    private final AtomicInteger cleanerCalls = new AtomicInteger();

    private final NameDirectory countingDirectory = new NameDirectory(value -> {
        cleanerCalls.incrementAndGet();
        return value.strip();
    });

    @Test
    void parse_shouldReturnSameName_whenNamesDifferOnlyInCase() {

        NameValue upperCase = authors.parse("JOHN GRISHAM").orElseThrow();
        NameValue mixedCase = authors.parse("John Grisham").orElseThrow();
        NameValue lowerCase = authors.parse("john grisham").orElseThrow();

        assertEquals(new NameValue("John Grisham", "john grisham"), upperCase);
        assertEquals(upperCase, mixedCase);
        assertEquals(upperCase, lowerCase);

    }

    @Test
    void parse_shouldWriteCapitalFirstLetterAndSmallOthers_whenNameHasCapitalsInside() {

        assertEquals("Sean Mccann", authors.parse("Sean McCann").orElseThrow().name());
        assertEquals("Suzanne Fisher Staples", authors.parse("SUZANNE FISHER STAPLES").orElseThrow().name());

    }

    @Test
    void parse_shouldCapitalizeFirstLetter_whenWordStartsWithSymbol() {
        assertEquals("Not Applicable (Na )", publishers.parse("NOT APPLICABLE (NA )").orElseThrow().name());
    }

    @Test
    void parse_shouldFormatInitials_whenNameIsAuthor() {

        NameValue withDots   = authors.parse("C.S. LEWIS").orElseThrow();
        NameValue withSpaces = authors.parse("C S Lewis").orElseThrow();

        assertEquals(new NameValue("C. S. Lewis", "c. s. lewis"), withDots);
        assertEquals(withDots, withSpaces);

    }

    @Test
    void parse_shouldNotFormatInitials_whenNameIsPublisher() {
        assertEquals("Scholastic Inc.", publishers.parse("SCHOLASTIC INC.").orElseThrow().name());
    }

    @Test
    void parse_shouldCapitalizeEveryWord_whenNameIsPublisher() {
        assertEquals("Book Of The Month Club", publishers.parse("Book of the Month Club").orElseThrow().name());
    }

    @Test
    void parse_shouldReturnEmpty_whenNothingIsLeftAfterCleaning() {
        assertEquals(Optional.empty(), authors.parse(" \u00A0 "));
    }

    @Test
    void parse_shouldCleanValueOnce_whenSameValueComesAgain() {

        NameValue first = countingDirectory.parse("Name").orElseThrow();

        countingDirectory.accept("Name", first);

        NameValue second = countingDirectory.parse("Name").orElseThrow();

        assertSame(first, second);
        assertEquals(1, cleanerCalls.get());

    }

    @Test
    void entries_shouldReturnEachNameOnce_whenSpellingsAreAccepted() {

        authors.accept("Stan Berenstain", authors.parse("Stan Berenstain").orElseThrow());
        authors.accept("Jan Berenstain", authors.parse("Jan Berenstain").orElseThrow());
        authors.accept("STAN BERENSTAIN", authors.parse("STAN BERENSTAIN").orElseThrow());

        assertEquals(Set.of(new NameValue("Stan Berenstain", "stan berenstain"),
                new NameValue("Jan Berenstain", "jan berenstain")), authors.entries());

    }

    @Test
    void entries_shouldNotContainName_whenNameWasOnlyParsed() {

        authors.parse("Stan Berenstain");

        assertEquals(Set.of(), authors.entries());

    }

}
