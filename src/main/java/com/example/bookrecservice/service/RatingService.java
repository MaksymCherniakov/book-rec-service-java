package com.example.bookrecservice.service;

import com.example.bookrecservice.dto.RatingDto;
import com.example.bookrecservice.mapper.RatingMapper;
import com.example.bookrecservice.model.Book;
import com.example.bookrecservice.model.Rating;
import com.example.bookrecservice.model.Reader;
import com.example.bookrecservice.repository.BookRepository;
import com.example.bookrecservice.repository.RatingRepository;
import com.example.bookrecservice.repository.ReaderRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class RatingService {

    private final RatingRepository ratingRepository;
    private final ReaderRepository readerRepository;
    private final BookRepository bookRepository;
    private final RatingMapper ratingMapper;

    public RatingService(RatingRepository ratingRepository, ReaderRepository readerRepository,
                         BookRepository bookRepository, RatingMapper ratingMapper) {

        this.ratingRepository   = ratingRepository;
        this.readerRepository   = readerRepository;
        this.bookRepository     = bookRepository;
        this.ratingMapper       = ratingMapper;

    }

    public Page<RatingDto> findAll(Pageable pageable) {
        return ratingRepository.findAll(pageable).map(ratingMapper::toDto);
    }

    public RatingDto findByUserIdAndIsbn(Integer userId, String isbn) {
        return ratingRepository.findByReaderUserIdAndBookIsbn(userId, isbn)
                .map(ratingMapper::toDto)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Rating of reader %d for book %s not found".formatted(userId, isbn)));
    }

    @Transactional
    public RatingDto rate(Integer userId, String isbn, Integer score) {

        Optional<Rating> existingRating = ratingRepository.findByReaderUserIdAndBookIsbn(userId, isbn);

        if (existingRating.isPresent()) {

            Rating rating = existingRating.get();
            rating.setScore(score);

            return ratingMapper.toDto(rating);

        }

        Reader reader = readerRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Reader %d not found".formatted(userId)));
        Book book = bookRepository.findByIsbn(isbn)
                .orElseThrow(() -> new EntityNotFoundException("Book %s not found".formatted(isbn)));

        return ratingMapper.toDto(ratingRepository.save(new Rating(reader, book, score)));

    }

    @Transactional
    public void delete(Integer userId, String isbn) {
        ratingRepository.deleteByReaderUserIdAndBookIsbn(userId, isbn);
    }

}
