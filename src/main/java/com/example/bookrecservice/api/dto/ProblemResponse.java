package com.example.bookrecservice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Only describes the error body in the OpenAPI document. The service writes it as a Spring ProblemDetail.
 */
@Schema(description = "Error in the Problem Details format (RFC 9457), Content-Type application/problem+json")
public record ProblemResponse(
        @Schema(description = "Short name of the HTTP status", example = "Bad Request")
        String title,

        @Schema(description = "HTTP status code of the response", example = "400")
        int status,

        @Schema(description = "What happened. Never has internal information", example = "Request is invalid")
        String detail,

        @Schema(description = "Path of the request that failed", example = "/api/v1/books/search")
        String instance,

        @Schema(description = "Every invalid parameter or field. Only in responses with status 400",
                nullable = true)
        List<ParameterError> errors) {
}
