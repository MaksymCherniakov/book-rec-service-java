package com.example.bookrecservice.dto;

import java.util.Set;

public record ReaderDto(Integer userId, Integer age, Set<String> tags) {
}
