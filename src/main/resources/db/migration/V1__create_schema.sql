CREATE SEQUENCE author_id_seq INCREMENT BY 50;

CREATE TABLE author
(

    id   BIGINT NOT NULL DEFAULT nextval('author_id_seq'),
    name TEXT   NOT NULL,

    CONSTRAINT author_pk PRIMARY KEY (id),
    CONSTRAINT author_name_not_empty_ck CHECK (name <> '')

);

ALTER SEQUENCE author_id_seq OWNED BY author.id;

CREATE UNIQUE INDEX author_name_lower_uk ON author (LOWER(name));

CREATE SEQUENCE publisher_id_seq INCREMENT BY 50;

CREATE TABLE publisher
(

    id   BIGINT NOT NULL DEFAULT nextval('publisher_id_seq'),
    name TEXT   NOT NULL,

    CONSTRAINT publisher_pk PRIMARY KEY (id),
    CONSTRAINT publisher_name_not_empty_ck CHECK (name <> '')

);

ALTER SEQUENCE publisher_id_seq OWNED BY publisher.id;

CREATE UNIQUE INDEX publisher_name_lower_uk ON publisher (LOWER(name));

CREATE SEQUENCE book_id_seq INCREMENT BY 50;

CREATE TABLE book
(

    id               BIGINT      NOT NULL DEFAULT nextval('book_id_seq'),
    isbn             VARCHAR(10) NOT NULL,
    title            TEXT        NOT NULL,
    author_id        BIGINT      NOT NULL,
    publisher_id     BIGINT      NOT NULL,
    publication_year SMALLINT,
    image_url_small  TEXT        NOT NULL,
    image_url_medium TEXT        NOT NULL,
    image_url_large  TEXT        NOT NULL,

    CONSTRAINT book_pk PRIMARY KEY (id),

    CONSTRAINT book_isbn_uk UNIQUE (isbn),

    CONSTRAINT book_isbn_format_ck      CHECK (isbn ~ '^([0-9]{9}[0-9X]|B[0-9A-Z]{9})$'),
    CONSTRAINT book_title_not_empty_ck  CHECK (title <> ''),
    CONSTRAINT book_publication_year_ck CHECK (publication_year BETWEEN 1450 AND 2005),

    CONSTRAINT book_author_fk       FOREIGN KEY (author_id)     REFERENCES author (id) ON DELETE NO ACTION,
    CONSTRAINT book_publisher_fk    FOREIGN KEY (publisher_id)  REFERENCES publisher (id) ON DELETE NO ACTION

);

ALTER SEQUENCE book_id_seq OWNED BY book.id;

CREATE SEQUENCE reader_id_seq INCREMENT BY 50;

CREATE TABLE reader
(

    id      BIGINT  NOT NULL DEFAULT nextval('reader_id_seq'),
    user_id INTEGER NOT NULL,
    age     SMALLINT,

    CONSTRAINT reader_pk PRIMARY KEY (id),

    CONSTRAINT reader_user_id_uk UNIQUE (user_id),

    CONSTRAINT reader_user_id_positive_ck CHECK (user_id > 0),
    CONSTRAINT reader_age_ck              CHECK (age BETWEEN 5 AND 100)

);

ALTER SEQUENCE reader_id_seq OWNED BY reader.id;

CREATE SEQUENCE tag_id_seq INCREMENT BY 50;

CREATE TABLE tag
(

    id   BIGINT NOT NULL DEFAULT nextval('tag_id_seq'),
    name TEXT   NOT NULL,

    CONSTRAINT tag_pk PRIMARY KEY (id),

    CONSTRAINT tag_name_uk UNIQUE (name),

    CONSTRAINT tag_name_not_empty_ck  CHECK (name <> ''),
    CONSTRAINT tag_name_lower_case_ck CHECK (name = LOWER(name))

);

ALTER SEQUENCE tag_id_seq OWNED BY tag.id;

CREATE TABLE reader_tag
(

    reader_id BIGINT NOT NULL,
    tag_id    BIGINT NOT NULL,

    CONSTRAINT reader_tag_pk PRIMARY KEY (reader_id, tag_id),

    CONSTRAINT reader_tag_reader_fk FOREIGN KEY (reader_id) REFERENCES reader (id) ON DELETE NO ACTION,
    CONSTRAINT reader_tag_tag_fk    FOREIGN KEY (tag_id)    REFERENCES tag (id) ON DELETE NO ACTION

);

CREATE TABLE rating
(

    reader_id BIGINT   NOT NULL,
    book_id   BIGINT   NOT NULL,
    score     SMALLINT NOT NULL,

    CONSTRAINT rating_pk PRIMARY KEY (reader_id, book_id),

    CONSTRAINT rating_score_ck CHECK (score BETWEEN 0 AND 10),

    CONSTRAINT rating_reader_fk FOREIGN KEY (reader_id) REFERENCES reader (id) ON DELETE NO ACTION,
    CONSTRAINT rating_book_fk   FOREIGN KEY (book_id)   REFERENCES book (id) ON DELETE NO ACTION

);
