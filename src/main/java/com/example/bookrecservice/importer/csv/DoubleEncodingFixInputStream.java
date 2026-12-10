package com.example.bookrecservice.importer.csv;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;

/**
 * Replaces the bytes {@code C3 3F C2} with {@code C3}: {@code C3 3F C2 B6} becomes {@code C3 B6}, which is {@code ö}
 * in UTF-8.
 */
final class DoubleEncodingFixInputStream extends FilterInputStream {

    private static final int LEAD         = 0xC3;
    private static final int BROKEN       = 0x3F;
    private static final int CONTINUATION = 0xC2;

    private final PushbackInputStream source;

    DoubleEncodingFixInputStream(InputStream in) {
        this(new PushbackInputStream(in, 2));
    }

    private DoubleEncodingFixInputStream(PushbackInputStream source) {
        super(source);
        this.source = source;
    }

    @Override
    public int read() throws IOException {

        int first = source.read();
        if (first != LEAD) {
            return first;
        }

        int second = source.read();
        if (second != BROKEN) {
            unread(second);
            return first;
        }

        int third = source.read();
        if (third == CONTINUATION) {
            return first;
        }

        unread(third);
        unread(second);

        return first;

    }

    @Override
    @SuppressWarnings("NullableProblems")
    public int read(byte[] buffer, int offset, int length) throws IOException {

        if (length == 0) {
            return 0;
        }

        int count = 0;

        while (count < length) {

            int value = read();

            if (value == -1) {
                break;
            }

            buffer[offset + count] = (byte) value;

            count++;

        }

        return count == 0 ? -1 : count;

    }

    private void unread(int value) throws IOException {
        if (value != -1) {
            source.unread(value);
        }
    }

}
