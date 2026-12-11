package com.example.bookrecservice.api.dto;

import com.example.bookrecservice.model.DataConstraints;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BookCreateRequest(
        @NotBlank @Pattern(regexp = DataConstraints.BOOK_ISBN_FORMAT, message = "must be a valid ISBN")
        @Schema(description = "ISBN: digits and upper case letters only", example = "0439136350")
        String isbn,

        @NotBlank @Size(max = 1000)
        @Schema(description = "Book title", example = "Harry Potter and the Prisoner of Azkaban (Book 3)")
        String title,

        @NotBlank @Size(max = 500)
        @Schema(description = "Author name; the author is created if it does not exist", example = "J. K. Rowling")
        String author,

        @NotBlank @Size(max = 500)
        @Schema(description = "Publisher name; the publisher is created if it does not exist", example = "Scholastic")
        String publisher,

        @Min(DataConstraints.BOOK_PUBLICATION_YEAR_MIN) @Max(DataConstraints.BOOK_PUBLICATION_YEAR_MAX)
        @Schema(description = "Year of publication, null if unknown", example = "1999")
        Integer publicationYear,

        @NotBlank @Size(max = 1000) @Pattern(regexp = "https?://.+", message = "must start with http:// or https://")
        @Schema(example = "http://images.amazon.com/images/P/0439136350.01.THUMBZZZ.jpg")
        String imageUrlSmall,

        @NotBlank @Size(max = 1000) @Pattern(regexp = "https?://.+", message = "must start with http:// or https://")
        @Schema(example = "http://images.amazon.com/images/P/0439136350.01.MZZZZZZZ.jpg")
        String imageUrlMedium,

        @NotBlank @Size(max = 1000) @Pattern(regexp = "https?://.+", message = "must start with http:// or https://")
        @Schema(example = "http://images.amazon.com/images/P/0439136350.01.LZZZZZZZ.jpg")
        String imageUrlLarge) {

    public BookRequest toRequest() {
        return new BookRequest(title, author, publisher, publicationYear, imageUrlSmall, imageUrlMedium,
                imageUrlLarge);
    }

}
