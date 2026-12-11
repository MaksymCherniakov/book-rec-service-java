package com.example.bookrecservice.api.service;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.api.dto.AuthorDto;
import com.example.bookrecservice.api.model.Author;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@PostgresDataJpaTest
class AuthorServiceTest {

    private static final Long UNKNOWN_ID = -1L;
    private static final String CURRENT_NAME = "John Ray Grisham";

    @Autowired
    private AuthorService authorService;

    @Autowired
    private TestEntityManager entityManager;

    private final Author author = new Author("John Grisham");

    @BeforeEach
    void saveAuthor() {
        entityManager.persistAndFlush(author);
        entityManager.clear();
    }

    @Test
    void findById_shouldReturnAuthor_whenAuthorExists() {
        assertEquals(new AuthorDto(author.getId(), author.getName()), authorService.findById(author.getId()));
    }

    @Test
    void findById_shouldThrowEntityNotFound_whenAuthorDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> authorService.findById(UNKNOWN_ID));
    }

    @Test
    void update_shouldChangeName_whenAuthorExists() {

        authorService.update(author.getId(), CURRENT_NAME);

        entityManager.flush();
        entityManager.clear();

        assertEquals(new AuthorDto(author.getId(), CURRENT_NAME), authorService.findById(author.getId()));

    }

    @Test
    void update_shouldThrowEntityNotFound_whenAuthorDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> authorService.update(UNKNOWN_ID, CURRENT_NAME));
    }
}
