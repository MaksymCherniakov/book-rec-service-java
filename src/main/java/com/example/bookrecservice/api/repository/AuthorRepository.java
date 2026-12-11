package com.example.bookrecservice.api.repository;

import com.example.bookrecservice.api.model.Author;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AuthorRepository extends JpaRepository<Author, Long> {

    @Query("""
            SELECT author
            FROM Author author
            WHERE LOWER(author.name) = LOWER(:name)
            """)
    Optional<Author> findByNameIgnoreCase(@Param("name") String name);

}
