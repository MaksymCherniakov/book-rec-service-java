package com.example.bookrecservice.api.repository;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.api.model.Publisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@PostgresDataJpaTest
class PublisherRepositoryTest {

    private static final String UNKNOWN_NAME = "Penguin Books";

    @Autowired
    private PublisherRepository publisherRepository;

    private final Publisher publisher = new Publisher("Scholastic");

    @BeforeEach
    void savePublisher() {
        publisherRepository.save(publisher);
    }

    @Test
    void findByNameIgnoreCase_shouldReturnPublisher_whenNameDiffersInCase() {
        Optional<Publisher> foundPublisher = publisherRepository.findByNameIgnoreCase(publisher.getName().toUpperCase());

        assertEquals(publisher.getId(), foundPublisher.orElseThrow().getId());
    }

    @Test
    void findByNameIgnoreCase_shouldReturnEmpty_whenNoPublisherHasName() {
        assertTrue(publisherRepository.findByNameIgnoreCase(UNKNOWN_NAME).isEmpty());
    }

}
