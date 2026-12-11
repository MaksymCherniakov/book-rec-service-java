-- Search groups the explicit ratings (1-10) by book. The index holds book_id and score of these ratings, so the
-- database reads them from the index only, already ordered by book, and does not read the rating table.
CREATE INDEX rating_book_id_explicit_score_idx ON rating (book_id) INCLUDE (score) WHERE score > 0;
