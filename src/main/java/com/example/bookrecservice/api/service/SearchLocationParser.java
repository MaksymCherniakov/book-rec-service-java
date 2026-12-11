package com.example.bookrecservice.api.service;

import com.example.bookrecservice.api.dto.ParameterError;
import com.example.bookrecservice.importer.clean.LocationParser;
import com.example.bookrecservice.importer.clean.TextCleaner;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Makes tags from the {@code location} parameter with the same steps as the import makes them from the location of a
 * reader. The import drops a part that is not valid; the search does not: it reports an error, so the client does
 * not get a wider result than it asked for.
 */
public final class SearchLocationParser {

    public static final int MAX_TAGS = 10;

    private static final String PARAMETER = "location";

    private SearchLocationParser() {
    }

    /**
     * @return the tags, or an empty list when the location is not valid; the reason is added to the errors
     */
    public static List<String> parse(String location, List<ParameterError> errors) {

        Set<String> tags = new LinkedHashSet<>();

        for (String part : location.split(",", -1)) {

            String cleanedPart = LocationParser.stripNonAlphanumericEnds(
                    TextCleaner.clean(part).toLowerCase(Locale.ROOT));

            if (LocationParser.letterCount(cleanedPart) == 0 || LocationParser.isPlaceholder(cleanedPart)) {
                errors.add(new ParameterError(PARAMETER, "contains an empty or invalid tag"));
                return List.of();
            }

            List<String> partTags = new ArrayList<>();

            for (String piece : cleanedPart.split("/")) {

                String tag = LocationParser.stripNonAlphanumericEnds(piece.strip());

                if (LocationParser.letterCount(tag) > 1 && !LocationParser.isPlaceholder(tag)) {
                    partTags.add(tag);
                }

            }

            if (partTags.isEmpty()) {
                errors.add(new ParameterError(PARAMETER, "contains an empty or invalid tag"));
                return List.of();
            }

            tags.addAll(partTags);

        }

        if (tags.size() > MAX_TAGS) {
            errors.add(new ParameterError(PARAMETER, "must have at most " + MAX_TAGS + " different tags"));
            return List.of();
        }

        return List.copyOf(tags);

    }

}
