package com.example.bookrecservice.api.controller;

import com.example.bookrecservice.api.config.ApiPaths;
import com.example.bookrecservice.api.config.OpenApiConfig;
import com.example.bookrecservice.api.dto.BookCreateRequest;
import com.example.bookrecservice.api.dto.BookDto;
import com.example.bookrecservice.api.dto.BookRequest;
import com.example.bookrecservice.api.dto.BookSearchItemDto;
import com.example.bookrecservice.api.dto.ListParams;
import com.example.bookrecservice.api.dto.PageResponse;
import com.example.bookrecservice.api.dto.SearchParams;
import com.example.bookrecservice.model.DataConstraints;
import com.example.bookrecservice.api.service.BookSearchService;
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
@RequestMapping(ApiPaths.BOOKS)
@Tag(name = "Books")
public class BookController {

    // only a valid ISBN matches; other paths (for example /search) go to their own methods
    // (?: ) is a group that does not capture: Spring does not allow capturing groups in a path
    private static final String ISBN_PATH = "/{isbn:(?:" + DataConstraints.BOOK_ISBN_FORMAT + ")}";

    static final Map<String, String> SORT_PROPERTIES = Map.of(
            "isbn", "isbn",
            "title", "title",
            "publicationYear", "publicationYear");

    static final Sort.Order DEFAULT_ORDER = Sort.Order.asc("isbn");

    private final BookService       bookService;
    private final BookSearchService bookSearchService;

    public BookController(BookService bookService, BookSearchService bookSearchService) {
        this.bookService       = bookService;
        this.bookSearchService = bookSearchService;
    }

    @GetMapping("/search")
    @Operation(summary = "Search the best rated books among a group of readers",
            description = "Only explicit ratings (1-10) are counted. A book needs at least 2 ratings from the "
                    + "selected readers. The reader must have all the tags of the location.")
    public PageResponse<BookSearchItemDto> search(@ParameterObject SearchParams params) {
        return PageResponse.from(bookSearchService.search(params));
    }

    @GetMapping
    @Operation(summary = "List books; sort: isbn, title, publicationYear")
    public PageResponse<BookDto> findAll(@ParameterObject ListParams params) {
        return PageResponse.from(bookService.findAll(pageable(params)));
    }

    @GetMapping(ISBN_PATH)
    @Operation(summary = "Get a book by ISBN")
    public BookDto findByIsbn(@PathVariable String isbn) {
        return bookService.findByIsbn(isbn);
    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @PostMapping
    @Operation(summary = "Create a book")
    public ResponseEntity<BookDto> create(@Valid @RequestBody BookCreateRequest request) {

        BookDto book = bookService.create(request.isbn(), request.toRequest());

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{isbn}")
                .buildAndExpand(book.isbn())
                .toUri();

        return ResponseEntity.created(location).body(book);

    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @PutMapping(ISBN_PATH)
    @Operation(summary = "Replace all fields of a book")
    public BookDto update(@PathVariable String isbn, @Valid @RequestBody BookRequest request) {
        return bookService.update(isbn, request);
    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @DeleteMapping(ISBN_PATH)
    @Operation(summary = "Delete a book; 409 if the book has ratings")
    public ResponseEntity<Void> delete(@PathVariable String isbn) {

        bookService.delete(isbn);

        return ResponseEntity.noContent().build();

    }

    static Pageable pageable(ListParams params) {
        return PagingParameters.pageable(params, SORT_PROPERTIES, DEFAULT_ORDER, "isbn");
    }

}
