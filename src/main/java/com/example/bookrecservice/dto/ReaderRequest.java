package com.example.bookrecservice.dto;

import java.util.Set;

public record ReaderRequest(Integer age, Set<String> tags) {
}
