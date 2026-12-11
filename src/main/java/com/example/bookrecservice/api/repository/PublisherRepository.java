package com.example.bookrecservice.api.repository;

import com.example.bookrecservice.api.model.Publisher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PublisherRepository extends JpaRepository<Publisher, Long> {

    @Query("""
            SELECT publisher
            FROM Publisher publisher
            WHERE LOWER(publisher.name) = LOWER(:name)
            """)
    Optional<Publisher> findByNameIgnoreCase(@Param("name") String name);

}
