package com.example.bookrecservice.importer;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

final class IsbnNormalizer {

    private static final Pattern NOT_ALLOWED    = Pattern.compile("[^\\dA-Z]");
    private static final Pattern VALID          = Pattern.compile("\\d{9}[\\dX]|B[\\dA-Z]{9}");

    private IsbnNormalizer() {
    }

    static Optional<String> normalize(String value) {

        String isbn = NOT_ALLOWED.matcher(value.toUpperCase(Locale.ROOT)).replaceAll("");

        if (VALID.matcher(isbn).matches()) {
            return Optional.of(isbn);
        }

        return Optional.empty();

    }

}
