package com.example.bookrecservice.api.service;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.api.dto.PublisherDto;
import com.example.bookrecservice.api.model.Publisher;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@PostgresDataJpaTest
class PublisherServiceTest {

    private static final Long UNKNOWN_ID = -1L;

    private static final String CURRENT_NAME = "Scholastic Inc.";

    private final Publisher publisher = new Publisher("Scholastic");

    @Autowired
    private PublisherService publisherService;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void savePublisher() {

        entityManager.persistAndFlush(publisher);
        entityManager.clear();

    }

    @Test
    void findById_shouldReturnPublisher_whenPublisherExists() {
        assertEquals(new PublisherDto(publisher.getId(), publisher.getName()),
                publisherService.findById(publisher.getId()));
    }

    @Test
    void findById_shouldThrowEntityNotFound_whenPublisherDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> publisherService.findById(UNKNOWN_ID));
    }

    @Test
    void update_shouldChangeName_whenPublisherExists() {

        publisherService.update(publisher.getId(), CURRENT_NAME);

        entityManager.flush();
        entityManager.clear();

        assertEquals(new PublisherDto(publisher.getId(), CURRENT_NAME), publisherService.findById(publisher.getId()));

    }

    @Test
    void update_shouldThrowEntityNotFound_whenPublisherDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> publisherService.update(UNKNOWN_ID, CURRENT_NAME));
    }

}
