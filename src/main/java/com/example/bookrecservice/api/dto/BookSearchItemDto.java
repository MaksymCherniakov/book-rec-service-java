package com.example.bookrecservice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A book of the search result with the rating that the selected group of readers gave to it")
public record BookSearchItemDto(
        @Schema(description = "ISBN-10 or Amazon ASIN, identifies the book", example = "0439136350")
        String isbn,

        @Schema(description = "Book title", example = "Harry Potter and the Prisoner of Azkaban (Book 3)")
        String title,

        @Schema(description = "Author name", example = "J. K. Rowling")
        String author,

        @Schema(description = "Publisher name", example = "Scholastic")
        String publisher,

        @Schema(description = "Year of publication, null if unknown", example = "1999")
        Integer publicationYear,

        @Schema(example = "http://images.amazon.com/images/P/0439136350.01.THUMBZZZ.jpg")
        String imageUrlSmall,

        @Schema(example = "http://images.amazon.com/images/P/0439136350.01.MZZZZZZZ.jpg")
        String imageUrlMedium,

        @Schema(example = "http://images.amazon.com/images/P/0439136350.01.LZZZZZZZ.jpg")
        String imageUrlLarge,

        @Schema(description = "Average of the ratings 1-10 that the selected readers gave to the book, "
                + "rounded to 2 decimal places. The rating 0 is not counted",
                example = "9.5")
        Double averageRating,

        @Schema(description = "Number of these ratings. At least 2: a book with one rating is not in the result",
                example = "2")
        Long ratingsCount) {
}
