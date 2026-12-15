package com.example.bookrecservice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record PublisherDto(
        @Schema(description = "Identifier of the publisher, does not change between imports", example = "1")
        Long id,

        @Schema(description = "Publisher name", example = "Scholastic")
        String name) {
}
