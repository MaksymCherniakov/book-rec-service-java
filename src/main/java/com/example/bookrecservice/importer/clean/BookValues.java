package com.example.bookrecservice.importer.clean;

import com.example.bookrecservice.model.DataConstraints;

import java.util.Optional;

public final class BookValues {

    private BookValues() {
    }

    /**
     * @return the year, or {@code null} if the year is not an integer from 1450 to 2005
     */
    public static Integer parseYear(String value) {
        return Numbers.parseInRange(value, DataConstraints.BOOK_PUBLICATION_YEAR_MIN, DataConstraints.BOOK_PUBLICATION_YEAR_MAX);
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
