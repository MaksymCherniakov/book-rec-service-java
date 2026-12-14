package com.example.bookrecservice.api.controller;

import com.example.bookrecservice.api.config.SecurityConfig;
import com.example.bookrecservice.api.dto.BookDto;
import com.example.bookrecservice.api.dto.PublisherDto;
import com.example.bookrecservice.api.dto.PublisherRequest;
import com.example.bookrecservice.api.service.BookService;
import com.example.bookrecservice.api.service.PublisherService;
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

@WebMvcTest(PublisherController.class)
@Import(SecurityConfig.class)
class PublisherControllerTest {

    private static final String PUBLISHERS_URL = "/api/v1/publishers";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private PublisherService publisherService;

    @MockitoBean
    private BookService bookService;

    private final PublisherDto publisher = new PublisherDto(7L, "Scholastic");

    private final PublisherRequest request = new PublisherRequest(publisher.name());

    private final PublisherRequest tooLongRequest = new PublisherRequest("x".repeat(501));

    private final BookDto book = new BookDto("0439136350", "Harry Potter and the Prisoner of Azkaban (Book 3)",
            "J. K. Rowling", publisher.name(), 1999,
            "http://images.amazon.com/images/P/0439136350.01.THUMBZZZ.jpg",
            "http://images.amazon.com/images/P/0439136350.01.MZZZZZZZ.jpg",
            "http://images.amazon.com/images/P/0439136350.01.LZZZZZZZ.jpg");

    @Test
    void findAll_shouldReturnPageWithSizeAndSort_whenParametersAreGiven() throws Exception {

        when(publisherService.findAll(any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(publisher), PageRequest.of(1, 5), 6));

        mockMvc.perform(get(PUBLISHERS_URL).param("page", "1").param("size", "5").param("sort", "id,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value(publisher.name()))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.size").value(5))
                .andExpect(jsonPath("$.page.totalElements").value(6))
                .andExpect(jsonPath("$.page.totalPages").value(2));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(publisherService).findAll(pageable.capture());

        assertEquals(PageRequest.of(1, 5, Sort.by(Sort.Order.desc("id"))), pageable.getValue());

    }

    @Test
    void findAll_shouldReturnBadRequest_whenSizeIsZero() throws Exception {

        mockMvc.perform(get(PUBLISHERS_URL).param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].parameter").value("size"));

    }

    @Test
    void findById_shouldReturnNotFound_whenPublisherDoesNotExist() throws Exception {

        when(publisherService.findById(publisher.id()))
                .thenThrow(new EntityNotFoundException("Publisher %d not found".formatted(publisher.id())));

        mockMvc.perform(get(PUBLISHERS_URL + "/" + publisher.id()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

    }

    @Test
    void findBooks_shouldReturnBooksOfPublisher_whenPublisherExists() throws Exception {

        when(bookService.findByPublisherId(any(Long.class), any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(book), PageRequest.of(0, 20), 1));

        mockMvc.perform(get(PUBLISHERS_URL + "/" + publisher.id() + "/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].publisher").value(publisher.name()));

    }

    @Test
    void create_shouldReturnCreatedWithLocation_whenNameIsValid() throws Exception {

        when(publisherService.create(publisher.name())).thenReturn(publisher);

        mockMvc.perform(post(PUBLISHERS_URL).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost" + PUBLISHERS_URL + "/" + publisher.id()));

    }

    @Test
    void create_shouldReturnBadRequest_whenNameIsTooLong() throws Exception {

        mockMvc.perform(post(PUBLISHERS_URL).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(tooLongRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].parameter").value("name"));

    }

    @Test
    void create_shouldReturnConflict_whenNameIsTaken() throws Exception {

        when(publisherService.create(publisher.name()))
                .thenThrow(new DataIntegrityViolationException("publisher_name_lower_uk"));

        mockMvc.perform(post(PUBLISHERS_URL).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());

    }

    @Test
    void update_shouldReturnPublisher_whenNameIsValid() throws Exception {

        when(publisherService.update(publisher.id(), publisher.name())).thenReturn(publisher);

        mockMvc.perform(put(PUBLISHERS_URL + "/" + publisher.id()).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(publisher.id()));

    }

    @Test
    void delete_shouldReturnNoContent_whenPublisherExists() throws Exception {

        mockMvc.perform(delete(PUBLISHERS_URL + "/" + publisher.id()).with(jwt()))
                .andExpect(status().isNoContent());

        verify(publisherService).delete(publisher.id());

    }

    @Test
    void delete_shouldReturnConflict_whenPublisherHasBooks() throws Exception {

        doThrow(new DataIntegrityViolationException("book_publisher_fk")).when(publisherService)
                .delete(publisher.id());

        mockMvc.perform(delete(PUBLISHERS_URL + "/" + publisher.id()).with(jwt()))
                .andExpect(status().isConflict());

    }

}
