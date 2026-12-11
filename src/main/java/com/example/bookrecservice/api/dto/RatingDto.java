package com.example.bookrecservice.api.dto;

public record RatingDto(Integer userId, String bookIsbn, Integer score) {
}
