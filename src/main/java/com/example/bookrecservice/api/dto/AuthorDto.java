package com.example.bookrecservice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record AuthorDto(
        @Schema(description = "Identifier of the author, does not change between imports", example = "1")
        Long id,

        @Schema(description = "Author name", example = "J. K. Rowling")
        String name) {
}
