package com.example.bookrecservice.api.repository;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.api.model.Author;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@PostgresDataJpaTest
class AuthorRepositoryTest {

    private static final String UNKNOWN_NAME = "Stephen King";

    @Autowired
    private AuthorRepository authorRepository;

    private final Author author = new Author("John Grisham");

    @BeforeEach
    void saveAuthor() {
        authorRepository.save(author);
    }

    @Test
    void findByNameIgnoreCase_shouldReturnAuthor_whenNameDiffersInCase() {

        Optional<Author> foundAuthor = authorRepository.findByNameIgnoreCase(author.getName().toUpperCase());

        assertEquals(author.getId(), foundAuthor.orElseThrow().getId());

    }

    @Test
    void findByNameIgnoreCase_shouldReturnEmpty_whenNoAuthorHasName() {
        assertTrue(authorRepository.findByNameIgnoreCase(UNKNOWN_NAME).isEmpty());
    }
}
