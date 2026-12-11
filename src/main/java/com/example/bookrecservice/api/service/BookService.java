package com.example.bookrecservice.api.service;

import com.example.bookrecservice.api.dto.BookDto;
import com.example.bookrecservice.api.dto.BookRequest;
import com.example.bookrecservice.api.mapper.BookMapper;
import com.example.bookrecservice.api.model.Author;
import com.example.bookrecservice.api.model.Book;
import com.example.bookrecservice.api.model.Publisher;
import com.example.bookrecservice.api.repository.AuthorRepository;
import com.example.bookrecservice.api.repository.BookRepository;
import com.example.bookrecservice.api.repository.PublisherRepository;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository        bookRepository;
    private final AuthorRepository      authorRepository;
    private final PublisherRepository   publisherRepository;
    private final BookMapper            bookMapper;

    public BookService(BookRepository bookRepository, AuthorRepository authorRepository,
                       PublisherRepository publisherRepository, BookMapper bookMapper) {
        this.bookRepository         = bookRepository;
        this.authorRepository       = authorRepository;
        this.publisherRepository    = publisherRepository;
        this.bookMapper             = bookMapper;
    }

    public Page<BookDto> findAll(Pageable pageable) {
        return bookRepository.findAll(pageable).map(bookMapper::toDto);
    }

    public BookDto findByIsbn(String isbn) {
        return bookMapper.toDto(getBook(isbn));
    }

    @Transactional
    public BookDto create(String isbn, BookRequest request) {

        if (bookRepository.existsByIsbn(isbn)) {
            throw new EntityExistsException("Book %s already exists".formatted(isbn));
        }

        Book book = new Book(
            isbn,
            request.title(),
            findOrCreateAuthor(request.author()),
            findOrCreatePublisher(request.publisher()),
            request.publicationYear(),
            bookMapper.toUrlImages(request)
        );

        return bookMapper.toDto(bookRepository.save(book));

    }

    @Transactional
    public BookDto update(String isbn, BookRequest request) {

        Book book = getBook(isbn);

        bookMapper.update(request, book);
        book.setAuthor(findOrCreateAuthor(request.author()));
        book.setPublisher(findOrCreatePublisher(request.publisher()));

        return bookMapper.toDto(book);

    }

    public Page<BookDto> findByAuthorId(Long authorId, Pageable pageable) {

        if (!authorRepository.existsById(authorId)) {
            throw new EntityNotFoundException("Author %d not found".formatted(authorId));
        }

        return bookRepository.findByAuthorId(authorId, pageable).map(bookMapper::toDto);

    }

    public Page<BookDto> findByPublisherId(Long publisherId, Pageable pageable) {

        if (!publisherRepository.existsById(publisherId)) {
            throw new EntityNotFoundException("Publisher %d not found".formatted(publisherId));
        }

        return bookRepository.findByPublisherId(publisherId, pageable).map(bookMapper::toDto);

    }

    @Transactional
    public void delete(String isbn) {
        bookRepository.delete(getBook(isbn));
    }

    private Book getBook(String isbn) {
        return bookRepository.findWithAuthorAndPublisherByIsbn(isbn)
                .orElseThrow(() -> new EntityNotFoundException("Book %s not found".formatted(isbn)));
    }

    private Author findOrCreateAuthor(String name) {
        String trimmedName = name.strip();
        return authorRepository.findByNameIgnoreCase(trimmedName)
                .orElseGet(() -> authorRepository.save(new Author(trimmedName)));
    }

    private Publisher findOrCreatePublisher(String name) {
        String trimmedName = name.strip();
        return publisherRepository.findByNameIgnoreCase(trimmedName)
                .orElseGet(() -> publisherRepository.save(new Publisher(trimmedName)));
    }

}
