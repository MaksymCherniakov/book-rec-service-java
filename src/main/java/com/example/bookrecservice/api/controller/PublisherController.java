package com.example.bookrecservice.api.controller;

import com.example.bookrecservice.api.config.ApiPaths;
import com.example.bookrecservice.api.config.OpenApiConfig;
import com.example.bookrecservice.api.dto.BookDto;
import com.example.bookrecservice.api.dto.ListParams;
import com.example.bookrecservice.api.dto.PageResponse;
import com.example.bookrecservice.api.dto.PublisherDto;
import com.example.bookrecservice.api.dto.PublisherRequest;
import com.example.bookrecservice.api.service.BookService;
import com.example.bookrecservice.api.service.PagingParameters;
import com.example.bookrecservice.api.service.PublisherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping(ApiPaths.PUBLISHERS)
@Tag(name = "Publishers")
public class PublisherController {

    private static final Map<String, String> SORT_PROPERTIES = Map.of("id", "id", "name", "name");
    private static final Sort.Order          DEFAULT_ORDER   = Sort.Order.asc("name");

    private final PublisherService publisherService;
    private final BookService      bookService;

    public PublisherController(PublisherService publisherService, BookService bookService) {
        this.publisherService = publisherService;
        this.bookService      = bookService;
    }

    @GetMapping
    @Operation(summary = "List publishers; sort: id, name")
    public PageResponse<PublisherDto> findAll(@ParameterObject ListParams params) {

        Pageable pageable = PagingParameters.pageable(params, SORT_PROPERTIES, DEFAULT_ORDER, "id");

        return PageResponse.from(publisherService.findAll(pageable));

    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a publisher by id")
    public PublisherDto findById(@PathVariable Long id) {
        return publisherService.findById(id);
    }

    @GetMapping("/{id}/books")
    @Operation(summary = "List books of a publisher; sort: isbn, title, publicationYear")
    public PageResponse<BookDto> findBooks(@PathVariable Long id, @ParameterObject ListParams params) {
        return PageResponse.from(bookService.findByPublisherId(id, BookController.pageable(params)));
    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @PostMapping
    @Operation(summary = "Create a publisher; 409 if the name is taken")
    public ResponseEntity<PublisherDto> create(@Valid @RequestBody PublisherRequest request) {

        PublisherDto publisher = publisherService.create(request.name());

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(publisher.id())
                .toUri();

        return ResponseEntity.created(location).body(publisher);

    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @PutMapping("/{id}")
    @Operation(summary = "Rename a publisher; 409 if the name is taken")
    public PublisherDto update(@PathVariable Long id, @Valid @RequestBody PublisherRequest request) {
        return publisherService.update(id, request.name());
    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a publisher; 409 if the publisher has books")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        publisherService.delete(id);

        return ResponseEntity.noContent().build();

    }

}
