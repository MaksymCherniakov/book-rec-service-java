package com.example.bookrecservice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record ListParams(
        @Schema(description = "Page number, starts at 0", example = "0", defaultValue = "0")
        Integer page,

        @Schema(description = "Page size, 1-100", example = "20", defaultValue = "20")
        Integer size,

        @Schema(description = "Sort as `property,direction`; direction is asc or desc", example = "title,asc")
        String sort) {
}
