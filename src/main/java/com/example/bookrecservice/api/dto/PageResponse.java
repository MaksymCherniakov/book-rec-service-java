package com.example.bookrecservice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;

public record PageResponse<T>(
        @Schema(description = "Items of the page; empty when the page is outside the result")
        List<T> content,

        PageInfo page) {

    public record PageInfo(
            @Schema(description = "Number of this page, starts with 0", example = "0")
            int number,

            @Schema(description = "Requested page size", example = "20")
            int size,

            @Schema(description = "Number of items on all pages", example = "205")
            long totalElements,

            @Schema(description = "Number of pages", example = "11")
            int totalPages) {
    }

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                new PageInfo(page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages()));
    }

}
