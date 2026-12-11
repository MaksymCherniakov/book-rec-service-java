package com.example.bookrecservice.api.service;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.api.dto.BookDto;
import com.example.bookrecservice.api.dto.BookRequest;
import com.example.bookrecservice.api.model.Author;
import com.example.bookrecservice.api.model.Book;
import com.example.bookrecservice.api.model.UrlImages;
import com.example.bookrecservice.api.model.Publisher;
import com.example.bookrecservice.api.repository.AuthorRepository;
import com.example.bookrecservice.api.repository.PublisherRepository;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@PostgresDataJpaTest
class BookServiceTest {

    private static final String NEW_ISBN = "0439064872";

    @Autowired
    private BookService bookService;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private PublisherRepository publisherRepository;

    @Autowired
    private TestEntityManager entityManager;

    private final Author    author      = new Author("J. K. Rowling");
    private final Publisher publisher   = new Publisher("Scholastic");

    private final Book book = new Book("0439136350", "Harry Potter and the Prisoner of Azkaban (Book 3)", author,
            publisher, 1999,
            new UrlImages("http://images.amazon.com/images/P/0439136350.01.THUMBZZZ.jpg",
                    "http://images.amazon.com/images/P/0439136350.01.MZZZZZZZ.jpg",
                    "http://images.amazon.com/images/P/0439136350.01.LZZZZZZZ.jpg"));

    private final BookRequest requestWithSavedNamesInUpperCase = new BookRequest(
            "Harry Potter and the Chamber of Secrets", author.getName().toUpperCase(),
            publisher.getName().toUpperCase(), null,
            "http://images.amazon.com/images/P/0439064872.01.THUMBZZZ.jpg",
            "http://images.amazon.com/images/P/0439064872.01.MZZZZZZZ.jpg",
            "http://images.amazon.com/images/P/0439064872.01.LZZZZZZZ.jpg");
    private final BookRequest requestWithNewNames = new BookRequest(
            "Harry Potter and the Prisoner of Azkaban", "Joanne Rowling", "Bloomsbury", 2004,
            book.getUrlImages().small(), book.getUrlImages().medium(), book.getUrlImages().large());

    @BeforeEach
    void saveBook() {

        entityManager.persist(author);
        entityManager.persist(publisher);
        entityManager.persist(book);
        entityManager.flush();
        entityManager.clear();

    }

    @Test
    void findByIsbn_shouldReturnBook_whenBookExists() {

        BookDto expectedBook = new BookDto(book.getIsbn(), book.getTitle(), author.getName(), publisher.getName(),
                book.getPublicationYear(), book.getUrlImages().small(), book.getUrlImages().medium(),
                book.getUrlImages().large());

        assertEquals(expectedBook, bookService.findByIsbn(book.getIsbn()));

    }

    @Test
    void findByIsbn_shouldThrowEntityNotFound_whenBookDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> bookService.findByIsbn(NEW_ISBN));
    }

    @Test
    void create_shouldUseSavedAuthorAndPublisher_whenNamesDifferOnlyInCase() {

        bookService.create(NEW_ISBN, requestWithSavedNamesInUpperCase);

        entityManager.flush();
        entityManager.clear();

        BookDto expectedBook = new BookDto(NEW_ISBN, requestWithSavedNamesInUpperCase.title(), author.getName(),
                publisher.getName(), requestWithSavedNamesInUpperCase.publicationYear(),
                requestWithSavedNamesInUpperCase.imageUrlSmall(), requestWithSavedNamesInUpperCase.imageUrlMedium(),
                requestWithSavedNamesInUpperCase.imageUrlLarge());

        assertEquals(expectedBook, bookService.findByIsbn(NEW_ISBN));

        assertEquals(1, authorRepository.count());
        assertEquals(1, publisherRepository.count());

    }

    @Test
    void create_shouldCreateAuthorAndPublisher_whenNamesAreNew() {

        bookService.create(NEW_ISBN, requestWithNewNames);

        entityManager.flush();
        entityManager.clear();

        BookDto expectedBook = new BookDto(NEW_ISBN, requestWithNewNames.title(), requestWithNewNames.author(),
                requestWithNewNames.publisher(), requestWithNewNames.publicationYear(),
                requestWithNewNames.imageUrlSmall(), requestWithNewNames.imageUrlMedium(),
                requestWithNewNames.imageUrlLarge());

        assertEquals(expectedBook, bookService.findByIsbn(NEW_ISBN));

        assertEquals(2, authorRepository.count());
        assertEquals(2, publisherRepository.count());

    }

    @Test
    void create_shouldThrowEntityExists_whenIsbnIsTaken() {
        String takenIsbn = book.getIsbn();

        assertThrows(EntityExistsException.class, () -> bookService.create(takenIsbn, requestWithNewNames));
    }

    @Test
    void update_shouldReplaceAllColumns_whenBookExists() {

        bookService.update(book.getIsbn(), requestWithNewNames);

        entityManager.flush();
        entityManager.clear();

        BookDto expectedBook = new BookDto(book.getIsbn(), requestWithNewNames.title(), requestWithNewNames.author(),
                requestWithNewNames.publisher(), requestWithNewNames.publicationYear(),
                requestWithNewNames.imageUrlSmall(), requestWithNewNames.imageUrlMedium(),
                requestWithNewNames.imageUrlLarge());

        assertEquals(expectedBook, bookService.findByIsbn(book.getIsbn()));

    }

    @Test
    void update_shouldThrowEntityNotFound_whenBookDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> bookService.update(NEW_ISBN, requestWithNewNames));
    }

}
