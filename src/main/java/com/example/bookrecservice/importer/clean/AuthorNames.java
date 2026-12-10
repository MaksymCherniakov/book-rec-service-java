package com.example.bookrecservice.importer.clean;

import java.util.Locale;
import java.util.StringJoiner;
import java.util.regex.Pattern;

public final class AuthorNames {

    private static final Pattern DOT_BEFORE_LETTER = Pattern.compile("\\.(?=\\p{L})");

    private AuthorNames() {
    }

    /**
     * Initials get the form {@code C. S. Lewis}: {@code C.S. Lewis} and {@code C S Lewis} become the same name.
     * The name must be cleaned by {@link TextCleaner} first.
     */
    public static String formatInitials(String name) {

        String spaced = DOT_BEFORE_LETTER.matcher(name).replaceAll(". ");

        StringJoiner result = new StringJoiner(" ");

        for (String word : spaced.split(" ")) {
            if (isSingleLetter(word)) {
                result.add(word.toUpperCase(Locale.ROOT) + ".");
            } else {
                result.add(word);
            }
        }

        return result.toString();

    }

    private static boolean isSingleLetter(String word) {
        return word.codePointCount(0, word.length()) == 1 && Character.isLetter(word.codePointAt(0));
    }

}
