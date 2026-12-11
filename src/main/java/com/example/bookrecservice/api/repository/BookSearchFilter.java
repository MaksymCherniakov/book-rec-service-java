package com.example.bookrecservice.api.repository;

import java.util.List;

public record BookSearchFilter(
        Integer minAge,
        Integer maxAge,
        List<String> tags,
        String author,
        Integer minYear,
        Integer maxYear) {
}
