package com.example.bookrecservice.api.service;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.api.dto.ReaderDto;
import com.example.bookrecservice.api.dto.ReaderRequest;
import com.example.bookrecservice.api.model.Reader;
import com.example.bookrecservice.api.model.Tag;
import com.example.bookrecservice.api.repository.TagRepository;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@PostgresDataJpaTest
class ReaderServiceTest {

    private static final Integer NEW_USER_ID = 2;

    @Autowired
    private ReaderService readerService;

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private TestEntityManager entityManager;

    private final Tag tag = new Tag("austin");

    private final Reader reader = new Reader(1, 30, Set.of(tag));

    private final ReaderRequest requestWithSavedAndNewTag   = new ReaderRequest(35, Set.of(tag.getName(), "texas"));
    private final ReaderRequest requestWithoutTags          = new ReaderRequest(null, Set.of());

    @BeforeEach
    void saveReader() {

        entityManager.persist(tag);
        entityManager.persist(reader);
        entityManager.flush();
        entityManager.clear();

    }

    @Test
    void findByUserId_shouldReturnReaderWithTags_whenReaderExists() {
        assertEquals(new ReaderDto(reader.getUserId(), reader.getAge(), Set.of(tag.getName())),
                readerService.findByUserId(reader.getUserId()));
    }

    @Test
    void findByUserId_shouldThrowEntityNotFound_whenReaderDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> readerService.findByUserId(NEW_USER_ID));
    }

    @Test
    void create_shouldUseSavedTagAndCreateNewTag_whenSomeTagsAreNew() {

        readerService.create(NEW_USER_ID, requestWithSavedAndNewTag);

        entityManager.flush();
        entityManager.clear();

        assertEquals(new ReaderDto(NEW_USER_ID, requestWithSavedAndNewTag.age(), requestWithSavedAndNewTag.tags()),
                readerService.findByUserId(NEW_USER_ID));
        assertEquals(2, tagRepository.count());

    }

    @Test
    void create_shouldThrowEntityExists_whenIdIsTaken() {
        Integer takenUserId = reader.getUserId();

        assertThrows(EntityExistsException.class, () -> readerService.create(takenUserId, requestWithSavedAndNewTag));
    }

    @Test
    void create_shouldThrowIllegalArgument_whenTagsAreEmpty() {
        assertThrows(IllegalArgumentException.class, () -> readerService.create(NEW_USER_ID, requestWithoutTags));
    }

    @Test
    void update_shouldReplaceAgeAndTags_whenReaderExists() {

        readerService.update(reader.getUserId(), requestWithSavedAndNewTag);

        entityManager.flush();
        entityManager.clear();

        assertEquals(new ReaderDto(reader.getUserId(), requestWithSavedAndNewTag.age(), requestWithSavedAndNewTag.tags()),
                readerService.findByUserId(reader.getUserId()));

    }

    @Test
    void update_shouldThrowEntityNotFound_whenReaderDoesNotExist() {
        assertThrows(EntityNotFoundException.class,
                () -> readerService.update(NEW_USER_ID, requestWithSavedAndNewTag));
    }

    @Test
    void update_shouldThrowIllegalArgument_whenTagsAreEmpty() {
        Integer userId = reader.getUserId();

        assertThrows(IllegalArgumentException.class, () -> readerService.update(userId, requestWithoutTags));
    }

}
