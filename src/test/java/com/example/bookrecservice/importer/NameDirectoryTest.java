package com.example.bookrecservice.importer;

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
    void add_shouldReturnSameName_whenNamesDifferOnlyInCase() {

        NameValue upperCase = authors.add("JOHN GRISHAM").orElseThrow();
        NameValue mixedCase = authors.add("John Grisham").orElseThrow();
        NameValue lowerCase = authors.add("john grisham").orElseThrow();

        assertEquals(new NameValue("John Grisham", "john grisham"), upperCase);
        assertEquals(upperCase, mixedCase);
        assertEquals(upperCase, lowerCase);

    }

    @Test
    void add_shouldWriteCapitalFirstLetterAndSmallOthers_whenNameHasCapitalsInside() {

        assertEquals("Sean Mccann", authors.add("Sean McCann").orElseThrow().name());
        assertEquals("Suzanne Fisher Staples", authors.add("SUZANNE FISHER STAPLES").orElseThrow().name());

    }

    @Test
    void add_shouldCapitalizeFirstLetter_whenWordStartsWithSymbol() {
        assertEquals("Not Applicable (Na )", publishers.add("NOT APPLICABLE (NA )").orElseThrow().name());
    }

    @Test
    void add_shouldFormatInitials_whenNameIsAuthor() {

        NameValue withDots   = authors.add("C.S. LEWIS").orElseThrow();
        NameValue withSpaces = authors.add("C S Lewis").orElseThrow();

        assertEquals(new NameValue("C. S. Lewis", "c. s. lewis"), withDots);
        assertEquals(withDots, withSpaces);

    }

    @Test
    void add_shouldNotFormatInitials_whenNameIsPublisher() {
        assertEquals("Scholastic Inc.", publishers.add("SCHOLASTIC INC.").orElseThrow().name());
    }

    @Test
    void add_shouldCapitalizeEveryWord_whenNameIsPublisher() {
        assertEquals("Book Of The Month Club", publishers.add("Book of the Month Club").orElseThrow().name());
    }

    @Test
    void add_shouldReturnEmpty_whenNothingIsLeftAfterCleaning() {
        assertEquals(Optional.empty(), authors.add(" \u00A0 "));
    }

    @Test
    void add_shouldCleanValueOnce_whenSameValueComesAgain() {

        NameValue first  = countingDirectory.add("Name").orElseThrow();
        NameValue second = countingDirectory.add("Name").orElseThrow();

        assertSame(first, second);
        assertEquals(1, cleanerCalls.get());

    }

    @Test
    void entries_shouldReturnEachNameOnce_whenSpellingsRepeat() {

        authors.add("Stan Berenstain");
        authors.add("Jan Berenstain");
        authors.add("STAN BERENSTAIN");

        assertEquals(Set.of(new NameValue("Stan Berenstain", "stan berenstain"),
                new NameValue("Jan Berenstain", "jan berenstain")), authors.entries());

    }

}
