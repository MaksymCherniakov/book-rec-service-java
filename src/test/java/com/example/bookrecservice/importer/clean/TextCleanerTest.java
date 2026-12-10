package com.example.bookrecservice.importer.clean;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextCleanerTest {

    @Test
    void clean_shouldDecodeEntity_whenValueHasNamedEntity() {
        assertEquals("Bright & early", TextCleaner.clean("Bright &amp; early"));
    }

    @Test
    void clean_shouldDecodeEntity_whenValueHasNumericReference() {
        assertEquals("łódź", TextCleaner.clean("&#322;&#243;d&#378;"));
    }

    @Test
    void clean_shouldDecodeOnlyOnce_whenEntityIsEscapedTwice() {
        assertEquals("&lt;b&gt;", TextCleaner.clean("&amp;lt;b&amp;gt;"));
    }

    @Test
    void clean_shouldReplaceNonBreakingSpace_whenValueHasU00A0AtTheEnd() {
        assertEquals("Low-Carb Dieting For Dummies", TextCleaner.clean("Low-Carb Dieting For Dummies\u00A0"));
    }

    @Test
    void clean_shouldTrimAndCollapseSpaces_whenValueHasExtraSpaces() {
        assertEquals("a b c", TextCleaner.clean("  a   b \u00A0 c  "));
    }

    @Test
    void clean_shouldReplaceLineBreakWithSpace_whenValueHasLineBreak() {
        assertEquals("cernusco s milan", TextCleaner.clean("cernusco s\r\n milan"));
    }

    @Test
    void clean_shouldKeepCaseAndQuotes_whenValueHasThem() {
        assertEquals("\"O\" Is for OUTLAW", TextCleaner.clean("\"O\" Is for OUTLAW"));
    }

}
