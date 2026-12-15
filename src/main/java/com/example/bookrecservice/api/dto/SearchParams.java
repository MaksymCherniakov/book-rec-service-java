package com.example.bookrecservice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record SearchParams(
        @Schema(description = "Minimum reader age, 5-100. When set, readers without a known age are not included",
                example = "30")
        Integer minAge,

        @Schema(description = "Maximum reader age, 5-100, not less than minAge. When set, readers without a known "
                + "age are not included", example = "35")
        Integer maxAge,

        @Schema(description = "Tags of the reader location, separated by commas. The reader must have ALL the "
                + "tags: `austin,texas` finds readers from austin AND texas, a reader with only texas is not "
                + "found. Case and spaces at the ends are ignored; `ferrol/spain` is two tags. 1-10 different "
                + "tags. A tag that is not in the database gives an empty result. An empty part (`austin,,texas`), "
                + "a part without letters (`75300`) or a placeholder (`n/a`, `none`, `unknown`) gives 400",
                example = "austin,texas")
        String location,

        @Schema(description = "Exact author name, ignoring case. An author that does not exist gives an empty "
                + "result", example = "J. K. Rowling")
        String author,

        @Schema(description = "Minimum publication year, 1450-2005. When set, books without a year are not included",
                example = "1990")
        Integer minYear,

        @Schema(description = "Maximum publication year, 1450-2005, not less than minYear. When set, books without "
                + "a year are not included", example = "2000")
        Integer maxYear,

        @Schema(description = "Page number, starts at 0", example = "0", defaultValue = "0")
        Integer page,

        @Schema(description = "Page size, 1-100", example = "20", defaultValue = "20")
        Integer size,

        @Schema(description = "Sort as `property,direction`; property is averageRating, ratingsCount, title, "
                + "publicationYear or isbn; direction is asc or desc (asc when omitted). Books with the same "
                + "value are ordered by averageRating desc, ratingsCount desc, isbn asc",
                example = "averageRating,desc", defaultValue = "averageRating,desc")
        String sort) {
}
