package com.example.bookrecservice.api.controller;

import com.example.bookrecservice.api.dto.BookCreateRequest;
import com.example.bookrecservice.api.config.SecurityConfig;
import com.example.bookrecservice.api.dto.BookDto;
import com.example.bookrecservice.api.dto.BookRequest;
import com.example.bookrecservice.api.dto.BookSearchItemDto;
import com.example.bookrecservice.api.dto.ParameterError;
import com.example.bookrecservice.api.dto.SearchParams;
import com.example.bookrecservice.api.service.BookSearchService;
import com.example.bookrecservice.api.service.BookService;
import com.example.bookrecservice.api.service.InvalidRequestException;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookController.class)
@Import(SecurityConfig.class)
class BookControllerTest {

    private static final String BOOKS_URL  = "/api/v1/books";
    private static final String SEARCH_URL = "/api/v1/books/search";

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

    // a body that breaks several rules at once: the answer must list all of them
    private final BookCreateRequest invalidCreateRequest = new BookCreateRequest("bad-isbn", " ", book.author(),
            book.publisher(), 1000, "ftp://cover", book.imageUrlMedium(), book.imageUrlLarge());

    private final BookSearchItemDto searchItem = new BookSearchItemDto(book.isbn(), book.title(), book.author(),
            book.publisher(), book.publicationYear(), book.imageUrlSmall(), book.imageUrlMedium(),
            book.imageUrlLarge(), 9.5, 2L);

    @Test
    void findAll_shouldReturnPageWithDefaultSort_whenNoParametersAreGiven() throws Exception {

        when(bookService.findAll(any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(book), PageRequest.of(0, 20), 1));

        mockMvc.perform(get(BOOKS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].isbn").value(book.isbn()))
                .andExpect(jsonPath("$.content[0].author").value(book.author()))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.page.totalPages").value(1));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(bookService).findAll(pageable.capture());

        assertEquals(Sort.by(Sort.Order.asc("isbn")), pageable.getValue().getSort());

    }

    @Test
    void findAll_shouldPassPageSizeAndSort_whenParametersAreGiven() throws Exception {

        when(bookService.findAll(any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(), PageRequest.of(2, 5), 0));

        mockMvc.perform(get(BOOKS_URL).param("page", "2").param("size", "5").param("sort", "title,desc"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(bookService).findAll(pageable.capture());

        assertEquals(PageRequest.of(2, 5, Sort.by(Sort.Order.desc("title"), Sort.Order.asc("isbn"))),
                pageable.getValue());

    }

    @Test
    void findAll_shouldReturnBadRequestWithAllErrors_whenPageSizeAndSortAreInvalid() throws Exception {

        mockMvc.perform(get(BOOKS_URL).param("page", "-1").param("size", "101").param("sort", "price,desc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.instance").value(BOOKS_URL))
                .andExpect(jsonPath("$.errors.length()").value(3))
                .andExpect(jsonPath("$.errors[?(@.parameter == 'page')]").exists())
                .andExpect(jsonPath("$.errors[?(@.parameter == 'size')]").exists())
                .andExpect(jsonPath("$.errors[?(@.parameter == 'sort')]").exists());

    }

    @Test
    void findAll_shouldReturnBadRequest_whenParameterIsUnknown() throws Exception {

        mockMvc.perform(get(BOOKS_URL).param("pagee", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].parameter").value("pagee"))
                .andExpect(jsonPath("$.errors[0].message").value("unknown parameter"));

    }

    @Test
    void findAll_shouldReturnBadRequest_whenParameterIsRepeated() throws Exception {

        mockMvc.perform(get(BOOKS_URL).param("size", "10", "20"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].parameter").value("size"))
                .andExpect(jsonPath("$.errors[0].message").value("duplicate parameter"));

    }

    @Test
    void findAll_shouldReturnBadRequest_whenPageIsNotANumber() throws Exception {

        mockMvc.perform(get(BOOKS_URL).param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].parameter").value("page"));

    }

    @Test
    void findByIsbn_shouldReturnBook_whenBookExists() throws Exception {

        when(bookService.findByIsbn(book.isbn())).thenReturn(book);

        mockMvc.perform(get(BOOKS_URL + "/" + book.isbn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isbn").value(book.isbn()))
                .andExpect(jsonPath("$.title").value(book.title()))
                .andExpect(jsonPath("$.publisher").value(book.publisher()))
                .andExpect(jsonPath("$.publicationYear").value(book.publicationYear()))
                .andExpect(jsonPath("$.imageUrlLarge").value(book.imageUrlLarge()));

    }

    @Test
    void findByIsbn_shouldReturnNotFound_whenBookDoesNotExist() throws Exception {

        String message = "Book %s not found".formatted(book.isbn());
        when(bookService.findByIsbn(book.isbn())).thenThrow(new EntityNotFoundException(message));

        mockMvc.perform(get(BOOKS_URL + "/" + book.isbn()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value(message))
                .andExpect(jsonPath("$.instance").value(BOOKS_URL + "/" + book.isbn()));

    }

    @Test
    void create_shouldReturnCreatedWithLocation_whenRequestIsValid() throws Exception {

        when(bookService.create(eq(book.isbn()), any(BookRequest.class))).thenReturn(book);

        mockMvc.perform(post(BOOKS_URL).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost" + BOOKS_URL + "/" + book.isbn()))
                .andExpect(jsonPath("$.isbn").value(book.isbn()));

        verify(bookService).create(book.isbn(), updateRequest);

    }

    @Test
    void create_shouldReturnBadRequestWithEveryInvalidField_whenBodyBreaksRules() throws Exception {

        mockMvc.perform(post(BOOKS_URL).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalidCreateRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(4))
                .andExpect(jsonPath("$.errors[?(@.parameter == 'isbn')]").exists())
                .andExpect(jsonPath("$.errors[?(@.parameter == 'title')]").exists())
                .andExpect(jsonPath("$.errors[?(@.parameter == 'publicationYear')]").exists())
                .andExpect(jsonPath("$.errors[?(@.parameter == 'imageUrlSmall')]").exists());

    }

    @Test
    void create_shouldReturnBadRequest_whenBodyIsNotJson() throws Exception {

        mockMvc.perform(post(BOOKS_URL).with(jwt()).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].parameter").value("body"));

    }

    @Test
    void create_shouldReturnConflict_whenIsbnAlreadyExists() throws Exception {

        String message = "Book %s already exists".formatted(book.isbn());
        when(bookService.create(eq(book.isbn()), any(BookRequest.class))).thenThrow(new EntityExistsException(message));

        mockMvc.perform(post(BOOKS_URL).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(createRequest)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(message));

    }

    @Test
    void update_shouldReturnBook_whenRequestIsValid() throws Exception {

        when(bookService.update(book.isbn(), updateRequest)).thenReturn(book);

        mockMvc.perform(put(BOOKS_URL + "/" + book.isbn()).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(book.title()));

    }

    @Test
    void update_shouldReturnNotFound_whenBookDoesNotExist() throws Exception {

        when(bookService.update(book.isbn(), updateRequest))
                .thenThrow(new EntityNotFoundException("Book %s not found".formatted(book.isbn())));

        mockMvc.perform(put(BOOKS_URL + "/" + book.isbn()).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isNotFound());

    }

    @Test
    void delete_shouldReturnNoContent_whenBookExists() throws Exception {

        mockMvc.perform(delete(BOOKS_URL + "/" + book.isbn()).with(jwt()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(bookService).delete(book.isbn());

    }

    @Test
    void delete_shouldReturnConflict_whenBookHasRatings() throws Exception {

        doThrow(new DataIntegrityViolationException("rating_book_fk"))
                .when(bookService).delete(book.isbn());

        mockMvc.perform(delete(BOOKS_URL + "/" + book.isbn()).with(jwt()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                // the database message is not shown to the client
                .andExpect(jsonPath("$.detail").value("The request conflicts with existing data"));

    }

    @Test
    void search_shouldReturnPageWithAverageRatingAndCount_whenParametersAreValid() throws Exception {

        when(bookSearchService.search(any(SearchParams.class))).thenReturn(
                new PageImpl<>(List.of(searchItem), PageRequest.of(0, 20), 1));

        mockMvc.perform(get(SEARCH_URL).param("minAge", "30").param("maxAge", "35")
                        .param("location", "austin,texas").param("author", book.author()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].isbn").value(searchItem.isbn()))
                .andExpect(jsonPath("$.content[0].averageRating").value(searchItem.averageRating()))
                .andExpect(jsonPath("$.content[0].ratingsCount").value(searchItem.ratingsCount()))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        ArgumentCaptor<SearchParams> params = ArgumentCaptor.forClass(SearchParams.class);
        verify(bookSearchService).search(params.capture());

        SearchParams expectedParams = new SearchParams(30, 35, "austin,texas", book.author(), null, null, null, null,
                null);
        assertEquals(expectedParams, params.getValue());

    }

    @Test
    void search_shouldReturnBadRequestWithErrors_whenServiceRejectsParameters() throws Exception {

        ParameterError error = new ParameterError("minAge", "must be less than or equal to maxAge");
        when(bookSearchService.search(any(SearchParams.class))).thenThrow(new InvalidRequestException(List.of(error)));

        mockMvc.perform(get(SEARCH_URL).param("minAge", "35").param("maxAge", "30"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.instance").value(SEARCH_URL))
                .andExpect(jsonPath("$.errors[0].parameter").value(error.parameter()))
                .andExpect(jsonPath("$.errors[0].message").value(error.message()));

    }

    @Test
    void search_shouldReturnBadRequest_whenParameterNameHasWrongCase() throws Exception {

        mockMvc.perform(get(SEARCH_URL).param("minage", "30"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].parameter").value("minage"))
                .andExpect(jsonPath("$.errors[0].message").value("unknown parameter"));

    }

    @Test
    void search_shouldReturnBadRequest_whenParameterIsRepeated() throws Exception {

        mockMvc.perform(get(SEARCH_URL).param("minAge", "30", "40"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].parameter").value("minAge"))
                .andExpect(jsonPath("$.errors[0].message").value("duplicate parameter"));

    }

    @Test
    void search_shouldReturnBadRequest_whenAgeIsNotANumber() throws Exception {

        mockMvc.perform(get(SEARCH_URL).param("minAge", "young"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].parameter").value("minAge"));

    }

    @Test
    void search_shouldReturnMethodNotAllowed_whenMethodIsPost() throws Exception {

        mockMvc.perform(post(SEARCH_URL).with(jwt()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "GET"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(405));

    }

    @Test
    void search_shouldReturnServerErrorWithoutDetails_whenServiceFails() throws Exception {

        when(bookSearchService.search(any(SearchParams.class)))
                .thenThrow(new IllegalStateException("connection to 10.0.0.5 refused"));

        mockMvc.perform(get(SEARCH_URL))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").value("Internal server error"))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());

    }

    @Test
    void unknownPath_shouldReturnNotFoundProblem_whenPathHasNoController() throws Exception {

        mockMvc.perform(get("/api/v1/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));

    }

}
