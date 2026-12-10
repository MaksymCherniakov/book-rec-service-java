package com.example.bookrecservice.importer.clean;

import java.util.Optional;

public final class BookValues {

    private BookValues() {
    }

    /**
     * @return the year, or {@code null} if the year is not an integer from 1450 to 2005
     */
    public static Integer parseYear(String value) {
        return Numbers.parseInRange(value, 1450, 2005);
    }

    /**
     * @return the trimmed URL, or an empty result if the value does not start with {@code http://} or {@code https://}
     */
    public static Optional<String> parseUrl(String value) {

        String url = value.strip();

        if (url.startsWith("http://") || url.startsWith("https://")) {
            return Optional.of(url);
        }

        return Optional.empty();

    }

}
