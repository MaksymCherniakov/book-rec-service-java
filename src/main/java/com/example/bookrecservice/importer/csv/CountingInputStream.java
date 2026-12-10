package com.example.bookrecservice.importer.csv;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

final class CountingInputStream extends FilterInputStream {

    private long bytesRead;

    CountingInputStream(InputStream in) {
        super(in);
    }

    @Override
    public int read() throws IOException {

        int value = super.read();

        if (value != -1) {
            bytesRead++;
        }

        return value;

    }

    @Override
    @SuppressWarnings("NullableProblems")
    public int read(byte[] buffer, int offset, int length) throws IOException {

        int count = super.read(buffer, offset, length);

        if (count > 0) {
            bytesRead += count;
        }

        return count;

    }

    long bytesRead() {
        return bytesRead;
    }

}
