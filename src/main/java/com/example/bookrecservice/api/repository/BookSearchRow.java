package com.example.bookrecservice.api.repository;

import java.math.BigDecimal;

/**
 * @param totalBooks the number of all books that match the search, the same in every row
 */
public record BookSearchRow(
        String isbn,
        String title,
        String author,
        String publisher,
        Integer publicationYear,
        String imageUrlSmall,
        String imageUrlMedium,
        String imageUrlLarge,
        BigDecimal averageRating,
        long ratingsCount,
        long totalBooks) {
}
