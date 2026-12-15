package com.example.bookrecservice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "One invalid query parameter, path variable or body field")
public record ParameterError(
        @Schema(description = "Name of the parameter or the body field; `body` when the whole body is unreadable",
                example = "minAge")
        String parameter,

        @Schema(description = "Why the value is not accepted", example = "must be less than or equal to maxAge")
        String message) {
}
