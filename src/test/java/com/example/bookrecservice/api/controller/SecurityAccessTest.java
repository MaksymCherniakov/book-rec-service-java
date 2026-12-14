package com.example.bookrecservice.api.controller;

import com.example.bookrecservice.api.config.SecurityConfig;
import com.example.bookrecservice.api.dto.BookCreateRequest;
import com.example.bookrecservice.api.dto.BookDto;
import com.example.bookrecservice.api.dto.BookRequest;
import com.example.bookrecservice.api.dto.BookSearchItemDto;
import com.example.bookrecservice.api.dto.SearchParams;
import com.example.bookrecservice.api.service.BookSearchService;
import com.example.bookrecservice.api.service.BookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// the access rules of the filter chain; the controller is only an example endpoint behind the rules
@WebMvcTest(BookController.class)
@Import(SecurityConfig.class)
class SecurityAccessTest {

    private static final String BOOKS_URL    = "/api/v1/books";
    private static final String SEARCH_URL   = "/api/v1/books/search";
    private static final String API_DOCS_URL = "/v3/api-docs";
    // a path that is not part of the API: everything outside the rules is denied
    private static final String OTHER_URL    = "/actuator/health";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private BookService bookService;

    @MockitoBean
    private BookSearchService bookSearchService;

    private final BookDto book = new BookDto("0439136350", "Harry Potter and the Prisoner of Azkaban (Book 3)",
            "J. K. Rowling", "Scholastic", 1999,
            "http://images.amazon.com/images/P/0439136350.01.THUMBZZZ.jpg",
            "http://images.amazon.com/images/P/0439136350.01.MZZZZZZZ.jpg",
            "http://images.amazon.com/images/P/0439136350.01.LZZZZZZZ.jpg");

    private final BookCreateRequest createRequest = new BookCreateRequest(book.isbn(), book.title(), book.author(),
            book.publisher(), book.publicationYear(), book.imageUrlSmall(), book.imageUrlMedium(),
            book.imageUrlLarge());

    private final BookRequest updateRequest = new BookRequest(book.title(), book.author(), book.publisher(),
            book.publicationYear(), book.imageUrlSmall(), book.imageUrlMedium(), book.imageUrlLarge());

    private final BookSearchItemDto searchItem = new BookSearchItemDto(book.isbn(), book.title(), book.author(),
            book.publisher(), book.publicationYear(), book.imageUrlSmall(), book.imageUrlMedium(),
            book.imageUrlLarge(), 9.5, 2L);

    // a token that the decoder rejects: bad signature, wrong issuer or expired
    private final String invalidToken = "invalid-token";

    @Test
    void findAll_shouldReturnOk_whenNoTokenIsSent() throws Exception {

        when(bookService.findAll(any())).thenReturn(new PageImpl<>(List.of(book), PageRequest.of(0, 20), 1));

        mockMvc.perform(get(BOOKS_URL))
                .andExpect(status().isOk());

    }

    @Test
    void findAll_shouldReturnOk_whenMethodIsHeadAndNoTokenIsSent() throws Exception {

        when(bookService.findAll(any())).thenReturn(new PageImpl<>(List.of(book), PageRequest.of(0, 20), 1));

        mockMvc.perform(head(BOOKS_URL))
                .andExpect(status().isOk());

    }

    @Test
    void search_shouldReturnOk_whenNoTokenIsSent() throws Exception {

        when(bookSearchService.search(any(SearchParams.class))).thenReturn(
                new PageImpl<>(List.of(searchItem), PageRequest.of(0, 20), 1));

        mockMvc.perform(get(SEARCH_URL).param("minAge", "30").param("maxAge", "35")
                        .param("location", "austin,texas"))
                .andExpect(status().isOk());

    }

    @Test
    void apiDocs_shouldNotRequireToken_whenNoTokenIsSent() throws Exception {

        // the springdoc endpoint is not part of this test slice, so the answer is 404, not 401
        mockMvc.perform(get(API_DOCS_URL))
                .andExpect(status().isNotFound());

    }

    @Test
    void create_shouldReturnUnauthorized_whenNoTokenIsSent() throws Exception {

        mockMvc.perform(post(BOOKS_URL).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(createRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE));

    }

    @Test
    void update_shouldReturnUnauthorized_whenNoTokenIsSent() throws Exception {

        mockMvc.perform(put(BOOKS_URL + "/" + book.isbn()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));

    }

    @Test
    void patch_shouldReturnUnauthorized_whenNoTokenIsSent() throws Exception {

        mockMvc.perform(patch(BOOKS_URL + "/" + book.isbn()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));

    }

    @Test
    void delete_shouldReturnUnauthorized_whenNoTokenIsSent() throws Exception {

        mockMvc.perform(delete(BOOKS_URL + "/" + book.isbn()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));

    }

    @Test
    void create_shouldReturnUnauthorized_whenTokenIsInvalid() throws Exception {

        when(jwtDecoder.decode(invalidToken)).thenThrow(new BadJwtException("Invalid token"));

        mockMvc.perform(post(BOOKS_URL).header(HttpHeaders.AUTHORIZATION, "Bearer " + invalidToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(createRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));

    }

    @Test
    void findAll_shouldReturnUnauthorized_whenTokenIsInvalid() throws Exception {

        when(jwtDecoder.decode(invalidToken)).thenThrow(new BadJwtException("Invalid token"));

        // a token that is sent must be valid, even when the endpoint is public
        mockMvc.perform(get(BOOKS_URL).header(HttpHeaders.AUTHORIZATION, "Bearer " + invalidToken))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));

    }

    @Test
    void create_shouldReturnCreated_whenTokenIsValid() throws Exception {

        when(bookService.create(eq(book.isbn()), any(BookRequest.class))).thenReturn(book);

        mockMvc.perform(post(BOOKS_URL).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated());

    }

    @Test
    void update_shouldReturnOk_whenTokenIsValid() throws Exception {

        when(bookService.update(book.isbn(), updateRequest)).thenReturn(book);

        mockMvc.perform(put(BOOKS_URL + "/" + book.isbn()).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk());

    }

    @Test
    void delete_shouldReturnNoContent_whenTokenIsValid() throws Exception {

        mockMvc.perform(delete(BOOKS_URL + "/" + book.isbn()).with(jwt()))
                .andExpect(status().isNoContent());

    }

    @Test
    void other_shouldReturnUnauthorized_whenPathIsOutsideTheApiAndNoTokenIsSent() throws Exception {

        mockMvc.perform(get(OTHER_URL))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));

    }

    @Test
    void other_shouldReturnForbidden_whenPathIsOutsideTheApiAndTokenIsValid() throws Exception {

        mockMvc.perform(get(OTHER_URL).with(jwt()))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.instance").value(OTHER_URL));

    }

}
