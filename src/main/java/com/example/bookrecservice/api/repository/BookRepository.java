package com.example.bookrecservice.api.repository;

import com.example.bookrecservice.api.model.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    @Override
    @EntityGraph(attributePaths = {"author", "publisher"})
    Page<Book> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"author", "publisher"})
    Optional<Book> findWithAuthorAndPublisherByIsbn(String isbn);

    @Query(value = """
            SELECT book
            FROM Book book
                JOIN FETCH book.author
                JOIN FETCH book.publisher
            WHERE book.author.id = :authorId
            """,
            countQuery = """
            SELECT COUNT(book)
            FROM Book book
            WHERE book.author.id = :authorId
            """)
    Page<Book> findByAuthorId(@Param("authorId") Long authorId, Pageable pageable);

    @Query(value = """
            SELECT book
            FROM Book book
                JOIN FETCH book.author
                JOIN FETCH book.publisher
            WHERE book.publisher.id = :publisherId
            """,
            countQuery = """
            SELECT COUNT(book)
            FROM Book book
            WHERE book.publisher.id = :publisherId
            """)
    Page<Book> findByPublisherId(@Param("publisherId") Long publisherId, Pageable pageable);

    Optional<Book> findByIsbn(String isbn);

    boolean existsByIsbn(String isbn);

    void deleteByIsbn(String isbn);

}
