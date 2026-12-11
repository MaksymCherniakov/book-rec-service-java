package com.example.bookrecservice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PublisherRequest(
        @NotBlank @Size(max = 500)
        @Schema(description = "Publisher name, unique ignoring case", example = "Scholastic")
        String name) {
}
