package com.example.bookrecservice.api.dto;

public record BookDto(
        String isbn,
        String title,
        String author,
        String publisher,
        Integer publicationYear,
        String imageUrlSmall,
        String imageUrlMedium,
        String imageUrlLarge) {
}
