package com.example.bookrecservice.api.repository;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.api.model.Author;
import com.example.bookrecservice.api.model.Book;
import com.example.bookrecservice.api.model.UrlImages;
import com.example.bookrecservice.api.model.Publisher;
import com.example.bookrecservice.api.model.Rating;
import com.example.bookrecservice.api.model.Reader;
import com.example.bookrecservice.api.model.Tag;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@PostgresDataJpaTest
class DatabaseConstraintsTest {

    @Autowired
    private TestEntityManager entityManager;

    private final Author    author      = new Author("Stan Berenstain");
    private final Author    sameAuthorInUpperCase    = new Author(author.getName().toUpperCase());

    private final Publisher publisher                = new Publisher("Random House");
    private final Publisher samePublisherInUpperCase = new Publisher(publisher.getName().toUpperCase());

    private final Book      book = new Book("039482492X", "C is for Clown", author, publisher, 1972,
            new UrlImages("http://images.amazon.com/images/P/039482492X.01.THUMBZZZ.jpg",
                    "http://images.amazon.com/images/P/039482492X.01.MZZZZZZZ.jpg",
                    "http://images.amazon.com/images/P/039482492X.01.LZZZZZZZ.jpg"));

    private final Tag tag             = new Tag("austin");
    private final Tag tagWithSameName = new Tag(tag.getName());
    private final Tag tagInUpperCase  = new Tag(tag.getName().toUpperCase());

    private final Reader    reader                  = new Reader(1, 30, Set.of(tag));
    private final Reader    readerWithoutRatings    = new Reader(2, null, Set.of(tag));
    private final Reader    readerOlderThan100      = new Reader(3, 101, Set.of(tag));
    private final Reader    readerWithSameUserId    = new Reader(reader.getUserId(), reader.getAge(), Set.of(tag));

    private final Rating    rating                  = new Rating(reader, book, 9);
    private final Rating    secondRatingOfSameBook  = new Rating(reader, book, 5);
    private final Rating    ratingAbove10           = new Rating(readerWithoutRatings, book, 11);

    private final Book bookWithSameIsbn = new Book(book.getIsbn(), book.getTitle(), author, publisher,
            book.getPublicationYear(), book.getUrlImages());
    private final Book bookWithLowerCaseIsbn = new Book(book.getIsbn().toLowerCase(), book.getTitle(), author,
            publisher, book.getPublicationYear(), book.getUrlImages());
    private final Book bookPublishedAfter2005 = new Book("0425117740", book.getTitle(), author, publisher, 2006,
            book.getUrlImages());

    @BeforeEach
    void saveData() {

        entityManager.persist(author);
        entityManager.persist(publisher);
        entityManager.persist(book);
        entityManager.persist(tag);
        entityManager.persist(reader);
        entityManager.persist(readerWithoutRatings);
        entityManager.persist(rating);
        entityManager.flush();
        entityManager.clear();

    }

    @Test
    void persist_shouldFail_whenAuthorNameDiffersOnlyInCase() {
        assertPersistViolates(sameAuthorInUpperCase, "author_name_lower_uk");
    }

    @Test
    void persist_shouldFail_whenPublisherNameDiffersOnlyInCase() {
        assertPersistViolates(samePublisherInUpperCase, "publisher_name_lower_uk");
    }

    @Test
    void persist_shouldFail_whenIsbnIsTaken() {
        assertPersistViolates(bookWithSameIsbn, "book_isbn_uk");
    }

    @Test
    void persist_shouldFail_whenIsbnIsNotUpperCase() {
        assertPersistViolates(bookWithLowerCaseIsbn, "book_isbn_format_ck");
    }

    @Test
    void persist_shouldFail_whenPublicationYearIsAfter2005() {
        assertPersistViolates(bookPublishedAfter2005, "book_publication_year_ck");
    }

    @Test
    void persist_shouldFail_whenTagNameIsTaken() {
        assertPersistViolates(tagWithSameName, "tag_name_uk");
    }

    @Test
    void persist_shouldFail_whenTagNameIsNotLowerCase() {
        assertPersistViolates(tagInUpperCase, "tag_name_lower_case_ck");
    }

    @Test
    void persist_shouldFail_whenUserIdIsTaken() {
        assertPersistViolates(readerWithSameUserId, "reader_user_id_uk");
    }

    @Test
    void persist_shouldFail_whenAgeIsAbove100() {
        assertPersistViolates(readerOlderThan100, "reader_age_ck");
    }

    @Test
    void persist_shouldFail_whenReaderHasAlreadyRatedBook() {
        assertPersistViolates(secondRatingOfSameBook, "rating_pk");
    }

    @Test
    void persist_shouldFail_whenScoreIsAbove10() {
        assertPersistViolates(ratingAbove10, "rating_score_ck");
    }

    @Test
    void remove_shouldFail_whenAuthorHasBooks() {
        assertRemoveViolates(Author.class, author.getId(), "book_author_fk");
    }

    @Test
    void remove_shouldFail_whenBookHasRatings() {
        assertRemoveViolates(Book.class, book.getId(), "rating_book_fk");
    }

    @Test
    void remove_shouldFail_whenTagBelongsToReaders() {
        assertRemoveViolates(Tag.class, tag.getId(), "reader_tag_tag_fk");
    }

    private void assertPersistViolates(Object entity, String constraintName) {

        ConstraintViolationException exception = assertThrows(ConstraintViolationException.class,
                () -> entityManager.persistAndFlush(entity));

        assertEquals(constraintName, exception.getConstraintName());

    }

    private void assertRemoveViolates(Class<?> entityType, Object id, String constraintName) {

        Object entity = entityManager.find(entityType, id);
        entityManager.remove(entity);

        ConstraintViolationException exception = assertThrows(ConstraintViolationException.class,
                entityManager::flush);

        assertEquals(constraintName, exception.getConstraintName());

    }

}
