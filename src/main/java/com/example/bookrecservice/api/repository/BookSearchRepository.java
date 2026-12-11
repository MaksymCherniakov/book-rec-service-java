package com.example.bookrecservice.api.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Search is one aggregating SQL query: the database selects the readers, takes their explicit ratings, groups them
 * by book, sorts and cuts the page. The query is built from fixed text parts; values from the user are only bound
 * parameters. The ratings are grouped first and only then joined with the book, the author and the publisher, so
 * these joins are made for the books of the result, not for every rating.
 */
@Repository
public class BookSearchRepository {

    private static final String START_RATED_BOOK = """
            WITH rated_book AS (
                SELECT
                    rating.book_id,
                    ROUND(AVG(rating.score), 2) AS average_rating,
                    COUNT(*) AS ratings_count
                FROM rating
            """;

    private static final String JOIN_READER = "        JOIN reader ON reader.id = rating.reader_id\n";
    private static final String JOIN_BOOK   = "        JOIN book ON book.id = rating.book_id\n";
    private static final String JOIN_AUTHOR = "        JOIN author ON author.id = book.author_id\n";

    private static final String WHERE_EXPLICIT_RATING = "    WHERE rating.score BETWEEN 1 AND 10\n";

    private static final String MIN_AGE  = "        AND reader.age >= :minAge\n";
    private static final String MAX_AGE  = "        AND reader.age <= :maxAge\n";
    private static final String AUTHOR   = "        AND LOWER(author.name) = LOWER(:author)\n";
    private static final String MIN_YEAR = "        AND book.publication_year >= :minYear\n";
    private static final String MAX_YEAR = "        AND book.publication_year <= :maxYear\n";

    // the reader must have all the tags: the number of found tags is the number of requested tags
    private static final String ALL_TAGS = """
                    AND rating.reader_id IN (
                        SELECT reader_tag.reader_id
                        FROM reader_tag
                            JOIN tag ON tag.id = reader_tag.tag_id
                        WHERE tag.name IN (:tags)
                        GROUP BY reader_tag.reader_id
                        HAVING COUNT(DISTINCT tag.id) = :tagCount
                    )
            """;

    private static final String END_RATED_BOOK = """
                GROUP BY rating.book_id
                HAVING COUNT(*) >= 2
            )
            """;

    private static final String SELECT_BOOKS = """
            SELECT
                book.isbn,
                book.title,
                author.name AS author,
                publisher.name AS publisher,
                book.publication_year,
                book.image_url_small,
                book.image_url_medium,
                book.image_url_large,
                rated_book.average_rating,
                rated_book.ratings_count,
                COUNT(*) OVER () AS total_books
            FROM rated_book
                JOIN book ON book.id = rated_book.book_id
                JOIN author ON author.id = book.author_id
                JOIN publisher ON publisher.id = book.publisher_id
            """;

    private static final String COUNT_BOOKS = """
            SELECT COUNT(*)
            FROM rated_book
            """;

    private final JdbcClient jdbcClient;

    public BookSearchRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /**
     * @param sortProperty {@code averageRating}, {@code ratingsCount}, {@code title}, {@code publicationYear} or
     *                     {@code isbn}
     * @param pageable     page number and size; its sort is not used
     */
    public Page<BookSearchRow> search(BookSearchFilter filter, String sortProperty, boolean ascending,
                                      Pageable pageable) {

        String ratedBook = ratedBook(filter);

        String pageSql = ratedBook + SELECT_BOOKS
                + "ORDER BY " + orderBy(sortProperty, ascending) + "\n"
                + "LIMIT :limit OFFSET :offset";

        List<BookSearchRow> rows = bind(jdbcClient.sql(pageSql), filter)
                .param("limit", pageable.getPageSize())
                .param("offset", pageable.getOffset())
                .query(BookSearchRow.class)
                .list();

        long total;
        if (!rows.isEmpty()) {
            total = rows.getFirst().totalBooks();
        } else if (pageable.getPageNumber() == 0) {
            total = 0;
        } else {
            // a page after the last one has no rows to take the total from
            total = bind(jdbcClient.sql(ratedBook + COUNT_BOOKS), filter).query(Long.class).single();
        }

        return new PageImpl<>(rows, pageable, total);

    }

    private static String ratedBook(BookSearchFilter filter) {

        StringBuilder sql = new StringBuilder(START_RATED_BOOK);

        boolean needsReader = filter.minAge() != null || filter.maxAge() != null;
        boolean needsAuthor = filter.author() != null;
        boolean needsBook   = needsAuthor || filter.minYear() != null || filter.maxYear() != null;

        if (needsReader) {
            sql.append(JOIN_READER);
        }
        if (needsBook) {
            sql.append(JOIN_BOOK);
        }
        if (needsAuthor) {
            sql.append(JOIN_AUTHOR);
        }

        sql.append(WHERE_EXPLICIT_RATING);

        if (filter.minAge() != null) {
            sql.append(MIN_AGE);
        }
        if (filter.maxAge() != null) {
            sql.append(MAX_AGE);
        }
        if (needsAuthor) {
            sql.append(AUTHOR);
        }
        if (filter.minYear() != null) {
            sql.append(MIN_YEAR);
        }
        if (filter.maxYear() != null) {
            sql.append(MAX_YEAR);
        }
        if (!filter.tags().isEmpty()) {
            sql.append(ALL_TAGS);
        }

        return sql.append(END_RATED_BOOK).toString();

    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec statement, BookSearchFilter filter) {

        JdbcClient.StatementSpec bound = statement;

        if (filter.minAge() != null) {
            bound = bound.param("minAge", filter.minAge());
        }
        if (filter.maxAge() != null) {
            bound = bound.param("maxAge", filter.maxAge());
        }
        if (filter.author() != null) {
            bound = bound.param("author", filter.author());
        }
        if (filter.minYear() != null) {
            bound = bound.param("minYear", filter.minYear());
        }
        if (filter.maxYear() != null) {
            bound = bound.param("maxYear", filter.maxYear());
        }
        if (!filter.tags().isEmpty()) {
            bound = bound.param("tags", filter.tags()).param("tagCount", filter.tags().size());
        }

        return bound;

    }

    // the chosen key goes first, then the default keys that are not used yet; isbn makes the order stable
    private static String orderBy(String sortProperty, boolean ascending) {

        String direction = ascending ? "ASC" : "DESC";

        return switch (sortProperty) {
            case "averageRating" ->
                    "rated_book.average_rating %s, rated_book.ratings_count DESC, book.isbn ASC"
                            .formatted(direction);
            case "ratingsCount" ->
                    "rated_book.ratings_count %s, rated_book.average_rating DESC, book.isbn ASC"
                            .formatted(direction);
            case "title" ->
                    "book.title %s, rated_book.average_rating DESC, rated_book.ratings_count DESC, book.isbn ASC"
                            .formatted(direction);
            case "publicationYear" ->
                    ("book.publication_year %s NULLS LAST, rated_book.average_rating DESC, "
                            + "rated_book.ratings_count DESC, book.isbn ASC").formatted(direction);
            case "isbn" -> "book.isbn %s".formatted(direction);
            default -> throw new IllegalArgumentException("Unknown sort property: " + sortProperty);
        };

    }

}
