package com.example.bookrecservice.repository;

import com.example.bookrecservice.model.Reader;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReaderRepository extends JpaRepository<Reader, Long> {

    @EntityGraph(attributePaths = "tags")
    Optional<Reader> findWithTagsByUserId(Integer userId);

    Optional<Reader> findByUserId(Integer userId);

    boolean existsByUserId(Integer userId);

    void deleteByUserId(Integer userId);

}
