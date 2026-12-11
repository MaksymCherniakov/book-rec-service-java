package com.example.bookrecservice.api.service;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.api.dto.RatingDto;
import com.example.bookrecservice.api.model.Author;
import com.example.bookrecservice.api.model.Book;
import com.example.bookrecservice.api.model.UrlImages;
import com.example.bookrecservice.api.model.Publisher;
import com.example.bookrecservice.api.model.Rating;
import com.example.bookrecservice.api.model.Reader;
import com.example.bookrecservice.api.model.Tag;
import com.example.bookrecservice.api.repository.RatingRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@PostgresDataJpaTest
class RatingServiceTest {

    private static final Integer UNKNOWN_USER_ID = 2;
    private static final String UNKNOWN_ISBN = "0000000000";
    private static final Integer CURRENT_SCORE = 7;

    @Autowired
    private RatingService ratingService;

    @Autowired
    private RatingRepository ratingRepository;

    @Autowired
    private TestEntityManager entityManager;

    private final Author author  = new Author("J. K. Rowling");

    private final Publisher publisher = new Publisher("Scholastic");

    private final Tag tag = new Tag("austin");

    private final Reader reader = new Reader(1, 30, Set.of(tag));

    private final Book ratedBook = new Book("0439136350", "Harry Potter and the Prisoner of Azkaban (Book 3)",
            author, publisher, 1999,
            new UrlImages("http://images.amazon.com/images/P/0439136350.01.THUMBZZZ.jpg",
                    "http://images.amazon.com/images/P/0439136350.01.MZZZZZZZ.jpg",
                    "http://images.amazon.com/images/P/0439136350.01.LZZZZZZZ.jpg"));
    private final Book unratedBook = new Book("0439064872", "Harry Potter and the Chamber of Secrets",
            author, publisher, 2000,
            new UrlImages("http://images.amazon.com/images/P/0439064872.01.THUMBZZZ.jpg",
                    "http://images.amazon.com/images/P/0439064872.01.MZZZZZZZ.jpg",
                    "http://images.amazon.com/images/P/0439064872.01.LZZZZZZZ.jpg"));

    private final Rating rating = new Rating(reader, ratedBook, 9);

    @BeforeEach
    void saveRating() {
        entityManager.persist(author);
        entityManager.persist(publisher);
        entityManager.persist(ratedBook);
        entityManager.persist(unratedBook);
        entityManager.persist(tag);
        entityManager.persist(reader);
        entityManager.persist(rating);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void findByUserIdAndIsbn_shouldReturnRating_whenRatingExists() {
        assertEquals(new RatingDto(reader.getUserId(), ratedBook.getIsbn(), rating.getScore()),
                ratingService.findByUserIdAndIsbn(reader.getUserId(), ratedBook.getIsbn()));
    }

    @Test
    void findByUserIdAndIsbn_shouldThrowEntityNotFound_whenReaderHasNotRatedBook() {
        Integer userId = reader.getUserId();
        String unratedIsbn = unratedBook.getIsbn();

        assertThrows(EntityNotFoundException.class, () -> ratingService.findByUserIdAndIsbn(userId, unratedIsbn));
    }

    @Test
    void rate_shouldReplaceScore_whenReaderHasRatedBook() {

        ratingService.rate(reader.getUserId(), ratedBook.getIsbn(), CURRENT_SCORE);

        entityManager.flush();
        entityManager.clear();

        assertEquals(new RatingDto(reader.getUserId(), ratedBook.getIsbn(), CURRENT_SCORE),
                ratingService.findByUserIdAndIsbn(reader.getUserId(), ratedBook.getIsbn()));
        assertEquals(1, ratingRepository.count());

    }

    @Test
    void rate_shouldCreateRating_whenReaderHasNotRatedBook() {

        ratingService.rate(reader.getUserId(), unratedBook.getIsbn(), CURRENT_SCORE);

        entityManager.flush();
        entityManager.clear();

        assertEquals(new RatingDto(reader.getUserId(), unratedBook.getIsbn(), CURRENT_SCORE),
                ratingService.findByUserIdAndIsbn(reader.getUserId(), unratedBook.getIsbn()));
        assertEquals(2, ratingRepository.count());

    }

    @Test
    void rate_shouldThrowEntityNotFound_whenReaderDoesNotExist() {

        String unratedIsbn = unratedBook.getIsbn();

        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class,
                () -> ratingService.rate(UNKNOWN_USER_ID, unratedIsbn, CURRENT_SCORE));

        assertEquals("Reader %d not found".formatted(UNKNOWN_USER_ID), exception.getMessage());

    }

    @Test
    void rate_shouldThrowEntityNotFound_whenBookDoesNotExist() {

        Integer userId = reader.getUserId();

        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class,
                () -> ratingService.rate(userId, UNKNOWN_ISBN, CURRENT_SCORE));

        assertEquals("Book %s not found".formatted(UNKNOWN_ISBN), exception.getMessage());

    }

}
