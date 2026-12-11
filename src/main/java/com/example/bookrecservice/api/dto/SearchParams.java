package com.example.bookrecservice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record SearchParams(
        @Schema(description = "Minimum reader age, 5-100", example = "30")
        Integer minAge,

        @Schema(description = "Maximum reader age, 5-100, not less than minAge", example = "35")
        Integer maxAge,

        @Schema(description = "Reader location tags separated by commas; the reader must have all of them",
                example = "austin,texas")
        String location,

        @Schema(description = "Exact author name, ignoring case", example = "J. K. Rowling")
        String author,

        @Schema(description = "Minimum publication year, 1450-2005", example = "1990")
        Integer minYear,

        @Schema(description = "Maximum publication year, 1450-2005, not less than minYear", example = "2000")
        Integer maxYear,

        @Schema(description = "Page number, starts at 0", example = "0", defaultValue = "0")
        Integer page,

        @Schema(description = "Page size, 1-100", example = "20", defaultValue = "20")
        Integer size,

        @Schema(description = "Sort as `property,direction`; property is averageRating, ratingsCount, title, "
                + "publicationYear or isbn; direction is asc or desc",
                example = "averageRating,desc", defaultValue = "averageRating,desc")
        String sort) {
}
