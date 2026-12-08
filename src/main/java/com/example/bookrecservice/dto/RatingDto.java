package com.example.bookrecservice.dto;

public record RatingDto(Integer userId, String bookIsbn, Integer score) {
}
