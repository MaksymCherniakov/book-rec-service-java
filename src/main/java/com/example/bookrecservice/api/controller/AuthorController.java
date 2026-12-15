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
@RequestMapping(ApiPaths.AUTHORS)
@Tag(name = "Authors")
public class AuthorController {

    private static final String ID_DESCRIPTION = "Identifier of the author; a value that is not a number gives 400";

    private static final Map<String, String> SORT_PROPERTIES = Map.of("id", "id", "name", "name");
    private static final Sort.Order          DEFAULT_ORDER   = Sort.Order.asc("name");

    private final AuthorService authorService;
    private final BookService   bookService;

    public AuthorController(AuthorService authorService, BookService bookService) {
        this.authorService = authorService;
        this.bookService   = bookService;
    }

    @GetMapping
    @Operation(summary = "List authors",
            description = "Allowed `sort` properties: id, name. Default is name,asc.")
    @ApiResponse(responseCode = "200", description = "A page of authors")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    public PageResponse<AuthorDto> findAll(@ParameterObject ListParams params) {

        Pageable pageable = PagingParameters.pageable(params, SORT_PROPERTIES, DEFAULT_ORDER, "id");

        return PageResponse.from(authorService.findAll(pageable));

    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an author by id")
    @ApiResponse(responseCode = "200", description = "The author")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NOT_FOUND)
    public AuthorDto findById(@Parameter(description = ID_DESCRIPTION, example = "1") @PathVariable Long id) {
        return authorService.findById(id);
    }

    @GetMapping("/{id}/books")
    @Operation(summary = "List books of an author",
            description = "Allowed `sort` properties: isbn, title, publicationYear. Default is isbn,asc.")
    @ApiResponse(responseCode = "200", description = "A page of books of the author")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NOT_FOUND)
    public PageResponse<BookDto> findBooks(
            @Parameter(description = ID_DESCRIPTION, example = "1") @PathVariable Long id,
            @ParameterObject ListParams params) {
        return PageResponse.from(
            bookService.findByAuthorId(id, BookController.pageable(params))
        );
    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @PostMapping
    @Operation(summary = "Create an author", description = "Names are compared ignoring case: a name that is "
            + "taken gives 409.")
    @ApiResponse(responseCode = "201", description = "The author is created",
            headers = @Header(name = "Location", description = "URL of the new author",
                    schema = @Schema(type = "string", example = "/api/v1/authors/1")))
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLICT)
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
    @Operation(summary = "Rename an author", description = "Names are compared ignoring case: a name that "
            + "another author has gives 409.")
    @ApiResponse(responseCode = "200", description = "The author after the change")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLICT)
    public AuthorDto update(
            @Parameter(description = ID_DESCRIPTION, example = "1") @PathVariable Long id,
            @Valid @RequestBody AuthorRequest request) {
        return authorService.update(id, request.name());
    }

    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an author", description = "An author that still has books cannot be deleted (409).")
    @ApiResponse(responseCode = "204", description = "The author is deleted")
    @ApiResponse(responseCode = "400", ref = OpenApiConfig.BAD_REQUEST)
    @ApiResponse(responseCode = "401", ref = OpenApiConfig.UNAUTHORIZED)
    @ApiResponse(responseCode = "404", ref = OpenApiConfig.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = OpenApiConfig.CONFLICT)
    public ResponseEntity<Void> delete(
            @Parameter(description = ID_DESCRIPTION, example = "1") @PathVariable Long id) {
        authorService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
