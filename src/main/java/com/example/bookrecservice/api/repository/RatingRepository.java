package com.example.bookrecservice.api.repository;

import com.example.bookrecservice.api.model.Rating;
import com.example.bookrecservice.api.model.RatingId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, RatingId> {

    @Override
    @EntityGraph(attributePaths = {"reader", "book"})
    Page<Rating> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"reader", "book"})
    Optional<Rating> findByReaderUserIdAndBookIsbn(Integer userId, String isbn);

    void deleteByReaderUserIdAndBookIsbn(Integer userId, String isbn);

}
