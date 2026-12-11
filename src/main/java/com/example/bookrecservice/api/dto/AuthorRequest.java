package com.example.bookrecservice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthorRequest(
        @NotBlank @Size(max = 500)
        @Schema(description = "Author name, unique ignoring case", example = "J. K. Rowling")
        String name) {
}
