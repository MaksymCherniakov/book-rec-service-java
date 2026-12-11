package com.example.bookrecservice.api.service;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.api.dto.BookDto;
import com.example.bookrecservice.api.model.Author;
import com.example.bookrecservice.api.model.Book;
import com.example.bookrecservice.api.model.Publisher;
import com.example.bookrecservice.api.model.UrlImages;
import com.example.bookrecservice.api.repository.BookRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The books of an author and of a publisher, and the deletes the API needs. The names are not in the dataset, so
 * the real data is never part of a result.
 */
@PostgresDataJpaTest
class BookListServiceTest {

    private static final long UNKNOWN_ID = Long.MAX_VALUE;

    private static final UrlImages IMAGES = new UrlImages("http://images.example.com/small.jpg",
            "http://images.example.com/medium.jpg", "http://images.example.com/large.jpg");

    @Autowired
    private BookService bookService;

    @Autowired
    private AuthorService authorService;

    @Autowired
    private PublisherService publisherService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private TestEntityManager entityManager;

    // a page for the requests that must fail before any book is read
    private final PageRequest firstPageOfTen = PageRequest.of(0, 10);

    private final Author    author      = new Author("List Test Author");
    private final Author    otherAuthor = new Author("List Test Other Author");
    private final Publisher publisher   = new Publisher("List Test Publisher");

    private final Book firstBook  = new Book("B100000001", "List Test Alpha", author, publisher, 1990, IMAGES);
    private final Book secondBook = new Book("B100000002", "List Test Beta", author, publisher, 1991, IMAGES);
    private final Book otherBook  = new Book("B100000003", "List Test Gamma", otherAuthor, publisher, 1992, IMAGES);

    private final BookDto firstBookDto = new BookDto(firstBook.getIsbn(), firstBook.getTitle(), author.getName(),
            publisher.getName(), firstBook.getPublicationYear(), IMAGES.small(), IMAGES.medium(), IMAGES.large());
    private final BookDto secondBookDto = new BookDto(secondBook.getIsbn(), secondBook.getTitle(), author.getName(),
            publisher.getName(), secondBook.getPublicationYear(), IMAGES.small(), IMAGES.medium(), IMAGES.large());
    private final BookDto otherBookDto = new BookDto(otherBook.getIsbn(), otherBook.getTitle(),
            otherAuthor.getName(), publisher.getName(), otherBook.getPublicationYear(), IMAGES.small(),
            IMAGES.medium(), IMAGES.large());

    @BeforeEach
    void saveBooks() {

        entityManager.persist(author);
        entityManager.persist(otherAuthor);
        entityManager.persist(publisher);
        entityManager.persist(firstBook);
        entityManager.persist(secondBook);
        entityManager.persist(otherBook);
        entityManager.flush();
        entityManager.clear();

    }

    @Test
    void findByAuthorId_shouldReturnOnlyBooksOfAuthorInGivenOrder_whenAuthorHasBooks() {

        PageRequest pageable = PageRequest.of(0, 10, Sort.by(Sort.Order.desc("title")));

        Page<BookDto> result = bookService.findByAuthorId(author.getId(), pageable);

        assertEquals(List.of(secondBookDto, firstBookDto), result.getContent());
        assertEquals(2, result.getTotalElements());

    }

    @Test
    void findByAuthorId_shouldReturnRequestedPage_whenPageSizeIsOne() {

        PageRequest pageable = PageRequest.of(1, 1, Sort.by(Sort.Order.asc("isbn")));

        Page<BookDto> result = bookService.findByAuthorId(author.getId(), pageable);

        assertEquals(List.of(secondBookDto), result.getContent());
        assertEquals(2, result.getTotalElements());

    }

    @Test
    void findByAuthorId_shouldThrowEntityNotFound_whenAuthorDoesNotExist() {
        assertThrows(EntityNotFoundException.class,
                () -> bookService.findByAuthorId(UNKNOWN_ID, firstPageOfTen));
    }

    @Test
    void findByPublisherId_shouldReturnBooksOfPublisher_whenPublisherHasBooks() {

        PageRequest pageable = PageRequest.of(0, 10, Sort.by(Sort.Order.asc("publicationYear")));

        Page<BookDto> result = bookService.findByPublisherId(publisher.getId(), pageable);

        assertEquals(List.of(firstBookDto, secondBookDto, otherBookDto), result.getContent());

    }

    @Test
    void findByPublisherId_shouldThrowEntityNotFound_whenPublisherDoesNotExist() {
        assertThrows(EntityNotFoundException.class,
                () -> bookService.findByPublisherId(UNKNOWN_ID, firstPageOfTen));
    }

    @Test
    void delete_shouldRemoveBook_whenBookExists() {

        bookService.delete(firstBook.getIsbn());
        entityManager.flush();

        assertFalse(bookRepository.existsByIsbn(firstBook.getIsbn()));

    }

    @Test
    void delete_shouldThrowEntityNotFound_whenBookDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> bookService.delete("B999999999"));
    }

    @Test
    void delete_shouldThrowEntityNotFound_whenAuthorDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> authorService.delete(UNKNOWN_ID));
    }

    @Test
    void delete_shouldThrowEntityNotFound_whenPublisherDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> publisherService.delete(UNKNOWN_ID));
    }

    @Test
    void delete_shouldFailOnFlush_whenAuthorStillHasBooks() {

        authorService.delete(author.getId());

        assertThrows(PersistenceException.class, () -> entityManager.flush());

    }

}
