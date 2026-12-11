package com.example.bookrecservice.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class RatingId implements Serializable {

    @Column(name = "reader_id")
    private Long readerId;

    @Column(name = "book_id")
    private Long bookId;

    protected RatingId() {
    }

    public RatingId(Long readerId, Long bookId) {
        this.readerId = readerId;
        this.bookId   = bookId;
    }

    public Long getReaderId() {
        return readerId;
    }

    public Long getBookId() {
        return bookId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RatingId otherId)) {
            return false;
        }
        return Objects.equals(readerId, otherId.readerId) && Objects.equals(bookId, otherId.bookId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(readerId, bookId);
    }

}
