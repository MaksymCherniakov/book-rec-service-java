package com.example.bookrecservice.importer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.StringJoiner;
import java.util.function.UnaryOperator;

/**
 * The names of authors or publishers of one import. A value from the file is cleaned once: the next time the same
 * value comes, the name is taken from the map.
 * <p>
 * Names that are the same when the case is ignored give the same {@link NameValue}.
 * <p>
 * Add a value only when the whole row is valid: a rejected row must not create a name.
 */
final class NameDirectory {

    private final UnaryOperator<String> cleaner;

    private final Map<String, NameValue> namesByValue = new HashMap<>();

    NameDirectory(UnaryOperator<String> cleaner) {
        this.cleaner = cleaner;
    }

    static NameDirectory authors() {
        return new NameDirectory(value -> AuthorNames.formatInitials(TextCleaner.clean(value)));
    }

    static NameDirectory publishers() {
        return new NameDirectory(TextCleaner::clean);
    }

    /**
     * @return the cleaned name, or an empty result if nothing is left of the value after cleaning
     */
    Optional<NameValue> add(String value) {

        NameValue known = namesByValue.get(value);

        if (known != null) {
            return Optional.of(known);
        }

        String cleaned = cleaner.apply(value);

        if (cleaned.isEmpty()) {
            return Optional.empty();
        }

        String name = toTitleCase(cleaned);

        NameValue nameValue = new NameValue(name, name.toLowerCase(Locale.ROOT));

        namesByValue.put(value, nameValue);

        return Optional.of(nameValue);

    }

    /** Every name once. */
    Set<NameValue> entries() {
        return new HashSet<>(namesByValue.values());
    }

    private static String toTitleCase(String name) {

        StringJoiner result = new StringJoiner(" ");

        for (String word : name.split(" ")) {
            result.add(capitalizeFirstLetter(word.toLowerCase(Locale.ROOT)));
        }

        return result.toString();

    }

    private static String capitalizeFirstLetter(String word) {

        int index = 0;

        while (index < word.length() && !Character.isLetter(word.codePointAt(index))) {
            index += Character.charCount(word.codePointAt(index));
        }

        if (index == word.length()) {
            return word;
        }

        int end = word.offsetByCodePoints(index, 1);

        return word.substring(0, index) + word.substring(index, end).toUpperCase(Locale.ROOT) + word.substring(end);

    }

}
