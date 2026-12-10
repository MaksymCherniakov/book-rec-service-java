package com.example.bookrecservice.importer.csv;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class DoubleEncodingFixInputStreamTest {

    private final byte[] brokenSequence = {0x44, (byte) 0xC3, 0x3F, (byte) 0xC2, (byte) 0xB6};

    private final byte[] incompleteSequence = {(byte) 0xC3, 0x3F, 0x41};

    private final byte[] repeatedLeadByte = {(byte) 0xC3, (byte) 0xC3, 0x3F, (byte) 0xC2, (byte) 0xB6};

    private final byte[] truncatedSequence = {0x41, (byte) 0xC3, 0x3F};

    @Test
    void read_shouldReplaceSequenceWithLeadByte_whenSequenceIsC33FC2() throws IOException {
        byte[] expected = {0x44, (byte) 0xC3, (byte) 0xB6};

        assertArrayEquals(expected, readAll(brokenSequence));
    }

    @Test
    void read_shouldKeepBytes_whenSequenceIsIncomplete() throws IOException {
        assertArrayEquals(incompleteSequence, readAll(incompleteSequence));
    }

    @Test
    void read_shouldReplaceSecondSequence_whenLeadByteIsRepeated() throws IOException {
        byte[] expected = {(byte) 0xC3, (byte) 0xC3, (byte) 0xB6};

        assertArrayEquals(expected, readAll(repeatedLeadByte));
    }

    @Test
    void read_shouldKeepBytes_whenFileEndsInsideSequence() throws IOException {
        assertArrayEquals(truncatedSequence, readAll(truncatedSequence));
    }

    private static byte[] readAll(byte[] content) throws IOException {
        try (DoubleEncodingFixInputStream stream = new DoubleEncodingFixInputStream(new ByteArrayInputStream(content))) {
            return stream.readAllBytes();
        }
    }

}
