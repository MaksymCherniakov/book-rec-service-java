package com.example.bookrecservice.api.controller;

import com.example.bookrecservice.api.config.SecurityConfig;
import com.example.bookrecservice.api.dto.AuthorDto;
import com.example.bookrecservice.api.dto.AuthorRequest;
import com.example.bookrecservice.api.dto.BookDto;
import com.example.bookrecservice.api.service.AuthorService;
import com.example.bookrecservice.api.service.BookService;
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

@WebMvcTest(AuthorController.class)
@Import(SecurityConfig.class)
class AuthorControllerTest {

    private static final String AUTHORS_URL = "/api/v1/authors";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private AuthorService authorService;

    @MockitoBean
    private BookService bookService;

    private final AuthorDto author = new AuthorDto(42L, "J. K. Rowling");

    private final AuthorRequest request = new AuthorRequest(author.name());

    private final AuthorRequest blankRequest = new AuthorRequest(" ");

    private final BookDto book = new BookDto("0439136350", "Harry Potter and the Prisoner of Azkaban (Book 3)",
            author.name(), "Scholastic", 1999,
            "http://images.amazon.com/images/P/0439136350.01.THUMBZZZ.jpg",
            "http://images.amazon.com/images/P/0439136350.01.MZZZZZZZ.jpg",
            "http://images.amazon.com/images/P/0439136350.01.LZZZZZZZ.jpg");

    @Test
    void findAll_shouldReturnPageSortedByNameByDefault_whenNoParametersAreGiven() throws Exception {

        when(authorService.findAll(any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(author), PageRequest.of(0, 20), 1));

        mockMvc.perform(get(AUTHORS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(author.id()))
                .andExpect(jsonPath("$.content[0].name").value(author.name()))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(authorService).findAll(pageable.capture());

        assertEquals(Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id")), pageable.getValue().getSort());

    }

    @Test
    void findAll_shouldReturnBadRequest_whenSortPropertyIsNotAllowed() throws Exception {

        mockMvc.perform(get(AUTHORS_URL).param("sort", "password,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].parameter").value("sort"));

    }

    @Test
    void findById_shouldReturnAuthor_whenAuthorExists() throws Exception {

        when(authorService.findById(author.id())).thenReturn(author);

        mockMvc.perform(get(AUTHORS_URL + "/" + author.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(author.name()));

    }

    @Test
    void findById_shouldReturnNotFound_whenAuthorDoesNotExist() throws Exception {

        String message = "Author %d not found".formatted(author.id());
        when(authorService.findById(author.id())).thenThrow(new EntityNotFoundException(message));

        mockMvc.perform(get(AUTHORS_URL + "/" + author.id()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(message));

    }

    @Test
    void findById_shouldReturnBadRequest_whenIdIsNotANumber() throws Exception {

        mockMvc.perform(get(AUTHORS_URL + "/rowling"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].parameter").value("id"));

    }

    @Test
    void findBooks_shouldReturnBooksOfAuthor_whenAuthorExists() throws Exception {

        when(bookService.findByAuthorId(any(Long.class), any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(book), PageRequest.of(0, 20), 1));

        mockMvc.perform(get(AUTHORS_URL + "/" + author.id() + "/books").param("sort", "title,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].isbn").value(book.isbn()))
                .andExpect(jsonPath("$.content[0].author").value(author.name()));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(bookService).findByAuthorId(any(Long.class), pageable.capture());

        assertEquals(Sort.by(Sort.Order.desc("title"), Sort.Order.asc("isbn")), pageable.getValue().getSort());

    }

    @Test
    void findBooks_shouldReturnNotFound_whenAuthorDoesNotExist() throws Exception {

        when(bookService.findByAuthorId(any(Long.class), any(Pageable.class)))
                .thenThrow(new EntityNotFoundException("Author %d not found".formatted(author.id())));

        mockMvc.perform(get(AUTHORS_URL + "/" + author.id() + "/books"))
                .andExpect(status().isNotFound());

    }

    @Test
    void create_shouldReturnCreatedWithLocation_whenNameIsValid() throws Exception {

        when(authorService.create(author.name())).thenReturn(author);

        mockMvc.perform(post(AUTHORS_URL).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost" + AUTHORS_URL + "/" + author.id()))
                .andExpect(jsonPath("$.id").value(author.id()));

    }

    @Test
    void create_shouldReturnBadRequestWithField_whenNameIsBlank() throws Exception {

        mockMvc.perform(post(AUTHORS_URL).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(blankRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].parameter").value("name"));

    }

    @Test
    void create_shouldReturnConflict_whenNameIsTaken() throws Exception {

        when(authorService.create(author.name())).thenThrow(new DataIntegrityViolationException("author_name_lower_uk"));

        mockMvc.perform(post(AUTHORS_URL).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

    }

    @Test
    void update_shouldReturnAuthor_whenNameIsValid() throws Exception {

        when(authorService.update(author.id(), author.name())).thenReturn(author);

        mockMvc.perform(put(AUTHORS_URL + "/" + author.id()).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(author.name()));

    }

    @Test
    void update_shouldReturnConflict_whenEntityAlreadyExists() throws Exception {

        when(authorService.update(author.id(), author.name())).thenThrow(new EntityExistsException("exists"));

        mockMvc.perform(put(AUTHORS_URL + "/" + author.id()).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());

    }

    @Test
    void delete_shouldReturnNoContent_whenAuthorExists() throws Exception {

        mockMvc.perform(delete(AUTHORS_URL + "/" + author.id()).with(jwt()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(authorService).delete(author.id());

    }

    @Test
    void delete_shouldReturnConflict_whenAuthorHasBooks() throws Exception {

        doThrow(new DataIntegrityViolationException("book_author_fk")).when(authorService).delete(author.id());

        mockMvc.perform(delete(AUTHORS_URL + "/" + author.id()).with(jwt()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

    }

    @Test
    void delete_shouldReturnNotFound_whenAuthorDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("Author not found")).when(authorService).delete(author.id());

        mockMvc.perform(delete(AUTHORS_URL + "/" + author.id()).with(jwt()))
                .andExpect(status().isNotFound());

    }

}
