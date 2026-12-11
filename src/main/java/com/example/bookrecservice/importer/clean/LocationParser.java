package com.example.bookrecservice.importer.clean;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The same location is repeated by many readers, so a value from the file is parsed once: the next time the same
 * value comes, the tags are taken from the map.
 */
public final class LocationParser {

    private static final Set<String> PLACEHOLDERS = Set.of("n/a", "na", "none", "unknown", "xxx");

    private final Map<String, LocationTags> tagsByLocation = new HashMap<>();

    public LocationTags parse(String location) {
        return tagsByLocation.computeIfAbsent(location, LocationParser::parseLocation);
    }

    private static LocationTags parseLocation(String location) {

        Set<String> tags = new HashSet<>();

        boolean partDropped = false;

        for (String part : location.split(",", -1)) {

            String cleanedPart = stripNonAlphanumericEnds(TextCleaner.clean(part).toLowerCase(Locale.ROOT));

            if (letterCount(cleanedPart) == 0 || PLACEHOLDERS.contains(cleanedPart)) {
                partDropped = true;
                continue;
            }

            for (String piece : cleanedPart.split("/")) {

                String tag = stripNonAlphanumericEnds(piece.strip());

                if (letterCount(tag) <= 1 || PLACEHOLDERS.contains(tag)) {
                    partDropped = true;
                    continue;
                }

                tags.add(tag);

            }

        }

        return new LocationTags(Set.copyOf(tags), partDropped);

    }

    public static boolean isPlaceholder(String value) {
        return PLACEHOLDERS.contains(value);
    }

    public static long letterCount(String value) {
        return value.codePoints().filter(Character::isLetter).count();
    }

    public static String stripNonAlphanumericEnds(String value) {

        int start = 0;
        int end   = value.length();

        while (start < end && !Character.isLetterOrDigit(value.codePointAt(start))) {
            start += Character.charCount(value.codePointAt(start));
        }

        while (end > start && !Character.isLetterOrDigit(value.codePointBefore(end))) {
            end -= Character.charCount(value.codePointBefore(end));
        }

        return value.substring(start, end);

    }

}
