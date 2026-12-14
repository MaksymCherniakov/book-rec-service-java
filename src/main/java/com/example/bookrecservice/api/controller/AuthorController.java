package com.example.bookrecservice.api.controller;

import com.example.bookrecservice.api.config.ApiPaths;
import com.example.bookrecservice.api.config.OpenApiConfig;
import com.example.bookrecservice.api.dto.AuthorDto;
import com.example.bookrecservice.api.dto.AuthorRequest;
import com.example.bookrecservice.api.dto.BookDto;
import com.example.bookrecservice.api.dto.ListParams;
import com.example.bookrecservice.api.dto.PageResponse;
import com.example.bookrecservice.api.service.AuthorService;
import com.example.bookrecservice.api.service.BookService;
import com.example.bookrecservice.api.service.PagingParameters;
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
@RequestMapping(ApiPaths.AUTHORS)
@Tag(name = "Authors")
public class AuthorController {

    private static final Map<String, String> SORT_PROPERTIES = Map.of("id", "id", "name", "name");
    private static final Sort.Order          DEFAULT_ORDER   = Sort.Order.asc("name");

    private final AuthorService authorService;
    private final BookService   bookService;

    public AuthorController(AuthorService authorService, BookService bookService) {
        this.authorService = authorService;
        this.bookService   = bookService;
    }

    @GetMapping
    @Operation(summary = "List authors; sort: id, name")
    public PageResponse<AuthorDto> findAll(@ParameterObject ListParams params) {

        Pageable pageable = PagingParameters.pageable(params, SORT_PROPERTIES, DEFAULT_ORDER, "id");

        return PageResponse.from(authorService.findAll(pageable));

    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an author by id")
    public AuthorDto findById(@PathVariable Long id) {
        return authorService.findById(id);
    }

    @GetMapping("/{id}/books")
    @Operation(summary = "List books of an author; sort: isbn, title, publicationYear")
    public PageResponse<BookDto> findBooks(@PathVariable Long id, @ParameterObject ListParams params) {
        return PageResponse.from(
            bookService.findByAuthorId(id, BookController.pageable(params))
        );
    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @PostMapping
    @Operation(summary = "Create an author; 409 if the name is taken")
    public ResponseEntity<AuthorDto> create(@Valid @RequestBody AuthorRequest request) {

        AuthorDto author = authorService.create(request.name());

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(author.id())
                .toUri();

        return ResponseEntity.created(location).body(author);

    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @PutMapping("/{id}")
    @Operation(summary = "Rename an author; 409 if the name is taken")
    public AuthorDto update(@PathVariable Long id, @Valid @RequestBody AuthorRequest request) {
        return authorService.update(id, request.name());
    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an author; 409 if the author has books")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        authorService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
