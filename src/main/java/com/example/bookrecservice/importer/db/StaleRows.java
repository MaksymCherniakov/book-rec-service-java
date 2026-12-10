package com.example.bookrecservice.importer.db;

import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Deletes the rows that are in the database, but not in the files of this import. The keys of the rows from the files
 * are in the staging tables of the three import phases. The order is the order of the foreign keys: first the tables
 * that refer to others.
 */
@Component
@SuppressWarnings("SqlResolve")
public class StaleRows {

    private static final String DELETE_RATINGS = """
            DELETE FROM rating
            WHERE NOT EXISTS (
                SELECT 1
                FROM staging_rating
                    JOIN reader ON reader.user_id = staging_rating.user_id
                    JOIN book ON book.isbn = staging_rating.isbn
                WHERE reader.id = rating.reader_id
                    AND book.id = rating.book_id
            )
            """;

    private static final String DELETE_READER_TAGS = """
            DELETE FROM reader_tag
            WHERE NOT EXISTS (
                SELECT 1
                FROM staging_reader_tag
                    JOIN reader ON reader.user_id = staging_reader_tag.user_id
                    JOIN tag ON tag.name = staging_reader_tag.tag_name
                WHERE reader.id = reader_tag.reader_id
                    AND tag.id = reader_tag.tag_id
            )
            """;

    private static final String DELETE_BOOKS = """
            DELETE FROM book
            WHERE NOT EXISTS (
                SELECT 1
                FROM staging_book
                WHERE staging_book.isbn = book.isbn
            )
            """;

    private static final String DELETE_READERS = """
            DELETE FROM reader
            WHERE NOT EXISTS (
                SELECT 1
                FROM staging_reader
                WHERE staging_reader.user_id = reader.user_id
            )
            """;

    private static final String DELETE_TAGS = """
            DELETE FROM tag
            WHERE NOT EXISTS (
                SELECT 1
                FROM staging_tag
                WHERE staging_tag.name = tag.name
            )
            """;

    private static final String DELETE_AUTHORS = """
            DELETE FROM author
            WHERE NOT EXISTS (
                SELECT 1
                FROM staging_author
                WHERE LOWER(staging_author.name) = LOWER(author.name)
            )
            """;

    private static final String DELETE_PUBLISHERS = """
            DELETE FROM publisher
            WHERE NOT EXISTS (
                SELECT 1
                FROM staging_publisher
                WHERE LOWER(staging_publisher.name) = LOWER(publisher.name)
            )
            """;

    public void delete(Connection connection) throws SQLException {
        SqlStatements.execute(connection, DELETE_RATINGS, DELETE_READER_TAGS, DELETE_BOOKS, DELETE_READERS,
                DELETE_TAGS, DELETE_AUTHORS, DELETE_PUBLISHERS);
    }

}
