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
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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

    private static final String ISBN_DESCRIPTION = "ISBN-10 (9 digits and a digit or X) or Amazon ASIN (B and 9 "
            + "letters or digits). A value in another format is not a book path and gives 404";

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
            description = "Takes the readers of the given age and location and returns the books that these "
                    + "readers rated best. Only the ratings 1-10 are counted, and a book needs at least 2 of them "
                    + "from the selected readers. Without parameters it is the top among all readers. All filters "
                    + "work together. A parameter that is not listed, or is given twice, gives 400.")
    @ApiResponse(responseCode = "200", description = "A page of books, the best rated first. Empty when nothing "
            + "matches or the page is outside the result")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    public PageResponse<BookSearchItemDto> search(@ParameterObject SearchParams params) {
        return PageResponse.from(bookSearchService.search(params));
    }

    @GetMapping
    @Operation(summary = "List books",
            description = "Allowed `sort` properties: isbn, title, publicationYear. Default is isbn,asc.")
    @ApiResponse(responseCode = "200", description = "A page of books")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    public PageResponse<BookDto> findAll(@ParameterObject ListParams params) {
        return PageResponse.from(bookService.findAll(pageable(params)));
    }

    @GetMapping(ISBN_PATH)
    @Operation(summary = "Get a book by ISBN")
    @ApiResponse(responseCode = "200", description = "The book")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NOT_FOUND)
    public BookDto findByIsbn(
            @Parameter(description = ISBN_DESCRIPTION, example = "0439136350") @PathVariable String isbn) {
        return bookService.findByIsbn(isbn);
    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @PostMapping
    @Operation(summary = "Create a book",
            description = "The author and the publisher are created when no one has that name (names are "
                    + "compared ignoring case).")
    @ApiResponse(responseCode = "201", description = "The book is created",
            headers = @Header(name = "Location", description = "URL of the new book",
                    schema = @Schema(type = "string", example = "/api/v1/books/0439136350")))
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLICT)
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
    @Operation(summary = "Replace all fields of a book",
            description = "The body has all the fields of the book except the ISBN.")
    @ApiResponse(responseCode = "200", description = "The book after the change")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NOT_FOUND)
    public BookDto update(
            @Parameter(description = ISBN_DESCRIPTION, example = "0439136350") @PathVariable String isbn,
            @Valid @RequestBody BookRequest request) {
        return bookService.update(isbn, request);
    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @DeleteMapping(ISBN_PATH)
    @Operation(summary = "Delete a book", description = "A book that still has ratings cannot be deleted (409).")
    @ApiResponse(responseCode = "204", description = "The book is deleted")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLICT)
    public ResponseEntity<Void> delete(
            @Parameter(description = ISBN_DESCRIPTION, example = "0439136350") @PathVariable String isbn) {

        bookService.delete(isbn);

        return ResponseEntity.noContent().build();

    }

    static Pageable pageable(ListParams params) {
        return PagingParameters.pageable(params, SORT_PROPERTIES, DEFAULT_ORDER, "isbn");
    }

}
