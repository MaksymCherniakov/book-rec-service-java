package com.example.bookrecservice.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "rating")
public class Rating {

    @EmbeddedId
    private RatingId id;

    @MapsId("readerId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reader_id")
    private Reader reader;

    @MapsId("bookId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id")
    private Book book;

    @Column(name = "score", nullable = false)
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer score;

    protected Rating() {
    }

    public Rating(Reader reader, Book book, Integer score) {

        this.id     = new RatingId(reader.getId(), book.getId());
        this.reader = reader;
        this.book   = book;
        this.score  = score;

    }

    public RatingId getId() {
        return id;
    }

    public Reader getReader() {
        return reader;
    }

    public Book getBook() {
        return book;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

}
