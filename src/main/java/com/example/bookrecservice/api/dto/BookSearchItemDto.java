package com.example.bookrecservice.api.dto;

public record BookSearchItemDto(
        String isbn,
        String title,
        String author,
        String publisher,
        Integer publicationYear,
        String imageUrlSmall,
        String imageUrlMedium,
        String imageUrlLarge,
        Double averageRating,
        Long ratingsCount) {
}
