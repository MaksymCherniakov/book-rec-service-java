package com.example.bookrecservice.api.service;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.api.dto.TagDto;
import com.example.bookrecservice.api.model.Tag;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@PostgresDataJpaTest
class TagServiceTest {

    private static final Long UNKNOWN_ID = -1L;

    @Autowired
    private TagService tagService;

    @Autowired
    private TestEntityManager entityManager;

    private final Tag tag = new Tag("austin");

    @BeforeEach
    void saveTag() {
        entityManager.persistAndFlush(tag);
        entityManager.clear();
    }

    @Test
    void findById_shouldReturnTag_whenTagExists() {
        assertEquals(new TagDto(tag.getId(), tag.getName()), tagService.findById(tag.getId()));
    }

    @Test
    void findById_shouldThrowEntityNotFound_whenTagDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> tagService.findById(UNKNOWN_ID));
    }

}
