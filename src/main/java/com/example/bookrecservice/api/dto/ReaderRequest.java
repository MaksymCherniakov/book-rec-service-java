package com.example.bookrecservice.api.dto;

import java.util.Set;

public record ReaderRequest(Integer age, Set<String> tags) {
}
