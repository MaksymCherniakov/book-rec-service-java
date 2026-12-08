-- search: readers with a tag
CREATE INDEX reader_tag_tag_id_reader_id_idx ON reader_tag (tag_id, reader_id);

-- search: the minAge / maxAge filter
CREATE INDEX reader_age_idx ON reader (age);

-- import: deleting old books checks the FK rating.book_id
CREATE INDEX rating_book_id_idx ON rating (book_id);

-- import: deleting old authors and publishers checks the FKs of book
CREATE INDEX book_author_id_idx ON book (author_id);
CREATE INDEX book_publisher_id_idx ON book (publisher_id);
