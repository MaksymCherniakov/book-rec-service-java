package com.example.bookrecservice.importer.clean;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.StringJoiner;
import java.util.function.UnaryOperator;

/**
 * The names of authors or publishers of one import. The map has the values of the valid rows of the file: a value that
 * is already in the map is not cleaned again.
 * <p>
 * Names that are the same when the case is ignored give the same {@link NameValue}.
 * <p>
 * {@link #parse} only cleans a value. A name becomes an entry of the directory when {@link #accept} is called, and it
 * must be called only when the whole row is valid: a rejected row must not create a name.
 */
public final class NameDirectory {

    private final UnaryOperator<String> cleaner;

    private final Map<String, NameValue> namesByValue = new HashMap<>();

    public NameDirectory(UnaryOperator<String> cleaner) {
        this.cleaner = cleaner;
    }

    public static NameDirectory authors() {
        return new NameDirectory(value -> AuthorNames.formatInitials(TextCleaner.clean(value)));
    }

    public static NameDirectory publishers() {
        return new NameDirectory(TextCleaner::clean);
    }

    /**
     * @return the cleaned name, or an empty result if nothing is left of the value after cleaning
     */
    public Optional<NameValue> parse(String value) {

        NameValue known = namesByValue.get(value);

        if (known != null) {
            return Optional.of(known);
        }

        String cleaned = cleaner.apply(value);

        if (cleaned.isEmpty()) {
            return Optional.empty();
        }

        String name = toTitleCase(cleaned);

        return Optional.of(new NameValue(name, name.toLowerCase(Locale.ROOT)));

    }

    /**
     * @param value the value from the file that {@link #parse} was called with
     * @param name  the result of {@link #parse}
     */
    public void accept(String value, NameValue name) {
        namesByValue.put(value, name);
    }

    /** Every accepted name once. */
    public Set<NameValue> entries() {
        return new HashSet<>(namesByValue.values());
    }

    /** The name of every accepted entry once. */
    public Set<String> names() {

        Set<String> names = new HashSet<>();

        for (NameValue entry : entries()) {
            names.add(entry.name());
        }

        return names;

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
