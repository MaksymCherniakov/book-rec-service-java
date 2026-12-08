package com.example.bookrecservice.dto;

public record BookRequest(
        String title,
        String author,
        String publisher,
        Integer publicationYear,
        String imageUrlSmall,
        String imageUrlMedium,
        String imageUrlLarge) {
}
