# Book Recommendation Service — Specification

> This is the single source of truth for tasks 5.1–5.7. If the code and this document do not match, first update
> SPEC.md, then the code.

## 1. Product overview

### What it is

A REST API microservice that recommends books based on reader ratings from the Books dataset (Kaggle, Amazon). The
data gets into the database through a CSV import. The API returns JSON and can also manage books, authors and
publishers.

### Who it is for

Client applications (a bookshop, a library, newsletters) that need books that are popular with a certain group of
readers.

### What problem it solves

The overall rating of a book does not show who gave the ratings. The service calculates book ratings **for a group
of readers**, limited by age and location.

### Main scenario

The best rated books among readers aged 30–35 from Austin, Texas:

```
GET /api/v1/books/search?minAge=30&maxAge=35&location=austin,texas
```

1. Select readers aged from `minAge` to `maxAge` who have all tags from `location`.
2. Take their explicit ratings (1–10).
3. For each book, calculate the average rating and the number of ratings. Keep books with at least 2 ratings.
4. Return a page of books sorted by average rating, highest first.

### What the series includes

- Database schema and migrations.
- Service layer with basic CRUD operations for all entities. The API exposes it for books, authors and
  publishers (section 4.6).
- Import of three CSV files with data cleaning. The import is started manually: the application starts with the
  `--import` argument (section 2.6).
- REST API: search for top books by age and location, CRUD for books, authors and publishers.
- Docker: an image of the application and Docker Compose with the application, PostgreSQL and Keycloak (section 6).

## 2. Dataset and cleaning rules

> **Invalid data is not lost.** A row that fails the checks is not loaded into the database. It is written to a
> file of rejected rows (`rejected-books.csv`, `rejected-users.csv`, `rejected-ratings.csv`). This data is checked
> separately, case by case. If a group of rows can be fixed, first the rules in this section are extended, then the
> import is run again.
>
> A row with a corrected value (age or year → `NULL`, a dropped part of the location) is imported and is not
> written to `rejected-*.csv`. The original value stays only in the log (`INFO` with the line number and the value).

Every rule has an ID (`BOOK-005`). Reviews refer to rules by these IDs. Code comments do not: the numbering can change.

### 2.1. Files

| File          | Columns                                                                                                               |
|---------------|-----------------------------------------------------------------------------------------------------------------------|
| `books.csv`   | `ISBN`, `Book-Title`, `Book-Author`, `Year-Of-Publication`, `Publisher`, `Image-URL-S`, `Image-URL-M`, `Image-URL-L` |
| `users.csv`   | `User-ID`, `Location`, `Age`                                                                                          |
| `ratings.csv` | `User-ID`, `ISBN`, `Book-Rating`                                                                                      |

Row parsing:

1. **PARSE-001** Separator `;`, values in quotes `"`, the first row is the header.
2. **PARSE-002** A row is parsed by a CSV parser that understands quotes, **not** by `split(";")`: a `;` inside quotes is part of
   the value (`&amp;`). A line break inside quotes is part of the value too: the record continues on the next line
   (`"cernusco s⏎, milan, italy"` — one record on two lines), the column cleaning treats the line break as a space.
3. **PARSE-003** A quote inside a value is escaped as `\"` → `"`.
4. **PARSE-004** HTML entities are decoded **once**, after the row is split into columns, and only in the columns where the
   column rules say so (`Book-Title`, `Book-Author`, `Publisher`, `Location`). The decoded result is not decoded
   again: `&amp;lt;` → `&lt;`, not `<`.
5. **PARSE-005** The number of columns is not the same as in the header — `ERROR` `malformed row`, the row is rejected.

**PARSE-007** The header (the first row) must have exactly the column names from the table above, in the same order, written
the same way (`Book-Title`, not `book-title`). The import reads the columns by their position, so a changed order
would write wrong data into the database. If a header is different, the import does not start and writes nothing to
the database: `ERROR` with the file name, the expected header and the header from the file.

**PARSE-006** Required test for the importer:

```
"039482492X";"C is for Clown: A Circus of \"C\" Words, (Bright &amp; early books for beginning beginners)";"Stan Berenstain";"1972";...
```

→ `Book-Title` = `C is for Clown: A Circus of "C" Words, (Bright & early books for beginning beginners)`,
`Book-Author` = `Stan Berenstain`, `Year-Of-Publication` = `1972`.

Examples of good and bad dataset rows for the rules of this section: `src/test/resources/fixtures/expected.md`.

### 2.2. Encoding

**ENC-001** All texts in the database are UTF-8.

- **ENC-002** `users.csv`, `ratings.csv` — read as ISO-8859-1.
- **ENC-003** `books.csv` — UTF-8, some titles are encoded twice (`Der KÃ?Â¶nig`):
    1. replace the bytes `C3 3F C2` with `C3` → `Der König`;
    2. decode as UTF-8, replace bytes that cannot be decoded with `�` (U+FFFD).

### 2.3. Books (`books.csv`)

**BOOK-001** **All columns except `Year-Of-Publication` are required.** An empty or invalid column — `ERROR` (line number,
column, value), the row is rejected; an empty column — `empty column`. Ratings for a rejected book are also
rejected (`unknown isbn`).

**`ISBN`**

- **BOOK-002** Normalization:
    1. upper case: `096788330x` → `096788330X`;
    2. remove everything except `0-9` and `A-Z`: `0486404242` + tab → `0486404242`;
    3. valid ISBN-10 `^[0-9]{9}[0-9X]$` or ASIN `^B[0-9A-Z]{9}$`. The check digit is not checked.
- **BOOK-003** Invalid (`3518365479<90`) — `ERROR` (`invalid isbn`), the row is rejected.
- **BOOK-004** Duplicate after normalization (`042511774X` / `042511774x`): the first **valid** row stays, the others are
  rejected and written to `rejected-books.csv` (`duplicate isbn`). The values of the other columns are not compared.

**`Book-Title`**

- **BOOK-005** Cleaning: decode HTML entities once (`&amp;` → `&`, `&amp;lt;` → `&lt;`), replace U+00A0 with a space, trim
  spaces at the ends, replace several spaces with one.
- **BOOK-006** Case and quotes do not change: `"O" Is for Outlaw`.

**`Book-Author`**

- **BOOK-007** Cleaning: decode HTML entities once (`&amp;` → `&`, `&amp;lt;` → `&lt;`), replace U+00A0 with a space, trim
  spaces at the ends, replace several spaces with one.
- **BOOK-008** Initials → format `C. S. Lewis`: add a space after a dot that comes before a letter (`C.S.` → `C. S.`); a word of
  one letter → capital letter with a dot (`C S Lewis` → `C. S. Lewis`).
- **BOOK-009** Names that are the same when case is ignored are one author (`JOHN GRISHAM` / `John Grisham`). The name is
  written with a capital first letter in every word and small other letters (`SUZANNE FISHER STAPLES` →
  `Suzanne Fisher Staples`, `Sean McCann` → `Sean Mccann`). Words are separated by spaces. This way all spellings
  of a name give the same text, and the result does not depend on the order of the rows.
- **BOOK-010** Placeholders (`Not Applicable (Na )`, `Unknown`, `Anonymous`, `Various` — ~400 books) are not rejected: this is a
  normal author name, all these books get one author with this name. So the book and its ratings are not lost.

**`Year-Of-Publication`**

- **BOOK-011** Trim spaces. Valid — an integer `1450`–`2005`. The limit `2005` is a fixed constant, not the current year: the
  dataset was collected in 2004, the year `2005` means announced books (46 books), `2006` and later are mistakes
  (`2030`, `2050`).
- **BOOK-012** Empty, `0`, `2006`, `2030`, not a number — the year is unknown, `NULL` is saved. `INFO` with the line number, the
  ISBN and the value (`year 0 -> NULL, isbn 3150000335`). The book and its ratings are imported.

**`Publisher`**

- **BOOK-013** Cleaning: decode HTML entities once (`&amp;` → `&`, `&amp;lt;` → `&lt;`), replace U+00A0 with a space, trim
  spaces at the ends, replace several spaces with one.
- **BOOK-014** Names that are the same when case is ignored are one publisher (`SCHOLASTIC` / `Scholastic`). The name is
  written with a capital first letter in every word and small other letters (`SCHOLASTIC` → `Scholastic`,
  `Book of the Month Club` → `Book Of The Month Club`). Words are separated by spaces. This way all spellings of a
  name give the same text, and the result does not depend on the order of the rows.
- **BOOK-015** Placeholders (`Not Applicable`, `Unknown`, `N/A`) are not rejected: this is a normal publisher name.

**`Image-URL-S`, `Image-URL-M`, `Image-URL-L`**

- **BOOK-016** Trim spaces. Valid — starts with `http://` or `https://`. We do not check if the URL works. Invalid — `ERROR`
  (`invalid url`), the row is rejected.

### 2.4. Readers (`users.csv`)

**`User-ID`**

- **READER-001** Trim spaces. Valid — an integer `> 0`, otherwise `ERROR` (`invalid user id`), the row is rejected.
- **READER-002** Duplicate: the first **valid** row stays, the others are rejected and written to `rejected-users.csv`
  (`duplicate user id`). The values of the other columns are not compared.

**`Age`**

- **READER-003** Trim spaces. Valid — an integer `5`–`100`.
- **READER-004** `NULL` — the age is unknown, `NULL` is saved, no message.
- **READER-005** Not a number, `< 5` or `> 100` (`0`, `244`) — the age is unknown, `NULL` is saved. `INFO` with the line number,
  the `User-ID` and the value (`age 244 -> NULL, user 12345`). The reader and their ratings are imported.

**`Location` → tags**

1. **READER-006** Split by comma.
2. **READER-007** For each part: decode HTML entities once (`&#322;` → `ł`), replace U+00A0 with a space, trim spaces at the ends,
   replace several spaces with one, lower case, remove characters that are not letters or digits from the ends
   (`"n/a"` → `n/a`).
3. **READER-008** A part is invalid if it is empty, has no letters (`75300`, `***`) or is a placeholder (`n/a`, `na`,
   `none`, `unknown`, `xxx`). An invalid part is dropped — `INFO` with the line number, the `User-ID` and the `Location`
   value, the reader is imported with the other tags.
4. **READER-009** Split each part by `/` (`ferrol / spain` → `ferrol`, `spain`). For each piece: trim spaces at the ends, remove
   characters that are not letters or digits from the ends. Drop the piece if it is empty, has no letters, has one
   letter or is a placeholder (`n/a`, `na`, `none`, `unknown`, `xxx`): `paris/na` → `paris`. A dropped piece —
   `INFO` with the line number, the `User-ID` and the `Location` value.
   Splitting by `/` happens **after** step 3, so `n/a` is not split into `n` and `a`, it is dropped as a whole.
5. **READER-010** Remove duplicate tags, this is not an error.
6. **READER-011** No tags are left (`n/a, , ***`, `a, b`) — `ERROR` (`no tags`), the reader and all their ratings are not imported
   (`unknown user`).

| `Location` | Result |
|---|---|
| `austin, texas, usa` | `austin`, `texas`, `usa` |
| `ferrol / spain, alabama, spain` | `ferrol`, `spain`, `alabama` |
| `toronto/newmarket, ontario, canada` | `toronto`, `newmarket`, `ontario`, `canada` |
| `barcelona, barcelona, spain` | `barcelona`, `spain` |
| `weston, ,` | `weston` (`INFO`) |
| `berlin, n/a, germany` | `berlin`, `germany` (`INFO`) |
| `a, texas, usa` | `texas`, `usa` (`INFO`) |
| `n/a, , ***` | `ERROR` |
| `a, b` | `ERROR` |

### 2.5. Ratings (`ratings.csv`)

**RATING-001** An empty or invalid column — `ERROR` (line number, column, value), the row is rejected; an empty
column — `empty column`.

**`User-ID`**

- **RATING-002** Trim spaces. Valid — an integer `> 0`, otherwise `ERROR` (`invalid user id`). The reader is not among the
  imported readers (they were not in `users.csv` or their row was rejected) — `ERROR` (`unknown user`).

**`ISBN`**

- **RATING-003** Normalization:
    1. upper case: `034545104x` → `034545104X`;
    2. remove everything except `0-9` and `A-Z`: `"0094749809` → `0094749809`, `#069580216X` → `069580216X`;
    3. valid ISBN-10 `^[0-9]{9}[0-9X]$` or ASIN `^B[0-9A-Z]{9}$`.
- **RATING-004** Invalid (`LÜBBE01720/2`) — `ERROR` (`invalid isbn`). The book is not among the imported books (it was not in
  `books.csv` or its row was rejected) — `ERROR` (`unknown isbn`).

**`Book-Rating`**

- **RATING-005** Trim spaces. Valid — an integer `0`–`10`, otherwise `ERROR` (`invalid rating`).
- **RATING-006** `0` is an implicit rating (the reader interacted with the book but did not rate it): it is saved, but it is not
  counted in the rating. Why: `0` is 716,109 of 1,149,780 ratings (62%). With them, the average would show not the
  quality of a book, but the share of implicit interactions: a book with 50 ratings of `9` and 100 ratings of `0`
  would get `3.0` instead of `9.0`.

**Duplicate (reader + ISBN after normalization)**

- **RATING-007** The row with the highest rating stays (if they are equal — the first one), the others are rejected and written
  to `rejected-ratings.csv` (`duplicate rating`).

### 2.6. Running the import and the import report

**Running**

- **IMPORT-001** The import is started manually: the application starts with the `--import` argument. Without the argument there
  is no import.
- **IMPORT-002** The import runs after the web server starts: the API works during the import.
- **IMPORT-003** After the import, the application keeps working. If the import fails, an `ERROR` with the reason is written to
  the log, and the application keeps working with the old data.
- **IMPORT-003a** In Docker Compose the import runs in its own container: the service `import` (profile `import`),
  the same image as the application, started with `--import` and without a web server. The container stops when the
  import is finished or has failed. The API keeps working in the `app` container. The folder with the CSV files is
  mounted into the container (read only), the folder for `rejected-*.csv` is mounted for writing.
- **IMPORT-004** Settings:
    - `app.import.input-dir` — folder with `books.csv`, `users.csv`, `ratings.csv`, default `./data`;
    - `app.import.rejected-dir` — folder for `rejected-*.csv`, default `./rejected`;
    - `app.import.show-log-info` — `true` to write the messages about single rows to the log, default `false`.
- **IMPORT-005** At least one of the three files is missing — the import does not start, `ERROR` with the file name.

**Report**

- **IMPORT-006** The import does not stop on a bad row.
- **IMPORT-007** `INFO` — the row is imported, maybe with a corrected value (`NULL` instead of age or year, a dropped part of the
  location).
- **IMPORT-008** `ERROR` — the row is rejected and its data did not get into the database.
- **IMPORT-008a** The `INFO` and `ERROR` messages about single rows are not shown by default (there can be hundreds of
  thousands of them; every rejected row is in `rejected-*.csv` with its description). They are shown when the setting
  `app.import.show-log-info` is `true` (the default is `false`), for example with the argument `--app.import.show-log-info=true`. The progress and the report of each file are always shown.
- **IMPORT-009** At the end of each file, after the line `finish import <file>`, a report is written to the log as JSON, every item on its own line: the file name, the time
  of the file, rows read, imported, `errors` (the number of rejected rows and the number for each reason) and `infos`
  (the number of corrected values and the number for each column, for example `"Age -> NULL": 1247`). After the last file, the
  import writes one more JSON: the files that were loaded, the time of each file, the start and end of the import and the
  total time.
- **IMPORT-010** Rejected rows are written to `rejected-books.csv`, `rejected-users.csv`, `rejected-ratings.csv` (UTF-8, `;`,
  values in quotes): the columns of the input file with the values of the row as they are in the input file, and one more column `Error` at
  the end with the description of the error: the reason (one value from the table below), the text of the "When" column of
  that table, and in brackets the line number in the input file where the record starts and, if one column caused the
  rejection (the first invalid one), its name and value. A row with a wrong number of columns is written as it is, with
  `Error` after its last value.
- **IMPORT-011** The files are overwritten on each run, the folder is `app.import.rejected-dir`.

**IMPORT-012** `reason` values (there are no others; the report groups rejected rows by them):

| `reason` | File | When |
|---|---|---|
| `malformed row` | all | the number of columns is not the same as in the header |
| `empty column` | all | a required column is empty |
| `invalid isbn` | `books.csv`, `ratings.csv` | the ISBN after normalization is not ISBN-10 and not ASIN |
| `duplicate isbn` | `books.csv` | the ISBN is already imported from an earlier row |
| `invalid url` | `books.csv` | `Image-URL-*` does not start with `http://` or `https://` |
| `invalid user id` | `users.csv`, `ratings.csv` | `User-ID` is not an integer `> 0` |
| `duplicate user id` | `users.csv` | the `User-ID` is already imported from an earlier row |
| `no tags` | `users.csv` | no tags are left from `Location` |
| `unknown user` | `ratings.csv` | the reader is not among the imported readers |
| `unknown isbn` | `ratings.csv` | the book is not among the imported books |
| `invalid rating` | `ratings.csv` | `Book-Rating` is not an integer `0`–`10` |
| `duplicate rating` | `ratings.csv` | this reader's rating for this book is already taken from another row |

**IMPORT-013** Progress: while a file is being read, the import writes an `INFO` line to the log each time another 5% of the
file is read (file name, its number and the number of files, percent of the file read, rows processed so far):
`users.csv (file 2 of 3): 45% read, rows processed 125486`. Each file is read once; the rows are not counted before the
import.
The percent is the share of the file bytes already read. When the whole file is read, the import writes one more line with the number of the rows that were really
processed: `books.csv (file 1 of 3): 100% read, rows processed 271379`.
Without the progress, a long import looks like a frozen application.
Before each file the import writes `start import <file>`, after it `finish import <file>`; the duration of the file is
the difference of the times of these two log lines. At the end the import writes the start time, the end time and the
duration of the whole import.

## 3. Domain model

### 3.1. Entities

The database checks every constraint in the tables below (`CHECK`, `UNIQUE`, FK). The import (section 2) cleans
the data before it writes it, so a constraint error during the import is a bug in the import, not bad data.

All foreign keys are `ON DELETE NO ACTION`: a record cannot be deleted while other records refer to it. The
import (section 5.2) deletes `rating` and `reader_tag` records first, then `book`, `reader`, `tag`, then
`author` and `publisher`.

Every table with its own records (`author`, `publisher`, `book`, `reader`, `tag`) has the primary key `id BIGINT`,
generated by the database from a sequence with the step 50 (`author_id_seq`, `publisher_id_seq`, `book_id_seq`,
`reader_id_seq`, `tag_id_seq`). The keys from the dataset (`ISBN`, `User-ID`) are ordinary `UNIQUE` columns: the import
finds records by them, the foreign keys use `id`. Why the step 50: the application takes one sequence value for 50
new records, knows their `id`s before the `INSERT` and writes them in batches. An `IDENTITY` column is not used: with
it every `INSERT` waits for the `id` from the database, records are written one by one, and Hibernate does not see the
sequence of an `IDENTITY` column when it validates the schema. The `id`s have gaps, this is normal. The `id`s are
internal: the API identifies a book by its ISBN (section 4.5).

**`book`**

| Column | Type | Constraints |
|---|---|---|
| `id` | `BIGINT` | PK, `DEFAULT nextval('book_id_seq')` |
| `isbn` | `VARCHAR(10)` | `NOT NULL`, `UNIQUE`, `CHECK (isbn ~ '^([0-9]{9}[0-9X]\|B[0-9A-Z]{9})$')`: ISBN-10 or ASIN, upper case |
| `title` | `TEXT` | `NOT NULL`, `CHECK (title <> '')` |
| `author_id` | `BIGINT` | `NOT NULL`, FK → `author.id`, `ON DELETE NO ACTION` |
| `publisher_id` | `BIGINT` | `NOT NULL`, FK → `publisher.id`, `ON DELETE NO ACTION` |
| `publication_year` | `SMALLINT` | `NULL` (year unknown), `CHECK (publication_year BETWEEN 1450 AND 2005)` |
| `image_url_small`, `image_url_medium`, `image_url_large` | `TEXT` | `NOT NULL` |

**`author`**, **`publisher`**

| Column | Type | Constraints |
|---|---|---|
| `id` | `BIGINT` | PK, `DEFAULT nextval('author_id_seq')` for `author`, `DEFAULT nextval('publisher_id_seq')` for `publisher` |
| `name` | `TEXT` | `NOT NULL`, `CHECK (name <> '')`, unique index on `LOWER(name)` |

**`reader`**

| Column | Type | Constraints |
|---|---|---|
| `id` | `BIGINT` | PK, `DEFAULT nextval('reader_id_seq')` |
| `user_id` | `INTEGER` | `NOT NULL`, `UNIQUE`, `User-ID` from the dataset, `CHECK (user_id > 0)` |
| `age` | `SMALLINT` | `NULL` (age unknown), `CHECK (age BETWEEN 5 AND 100)` |

**`tag`**

| Column | Type | Constraints |
|---|---|---|
| `id` | `BIGINT` | PK, `DEFAULT nextval('tag_id_seq')` |
| `name` | `TEXT` | `NOT NULL`, `UNIQUE`, `CHECK (name <> '')`, `CHECK (name = LOWER(name))` |

**`reader_tag`**

| Column | Type | Constraints |
|---|---|---|
| `reader_id` | `BIGINT` | `NOT NULL`, FK → `reader.id`, `ON DELETE NO ACTION` |
| `tag_id` | `BIGINT` | `NOT NULL`, FK → `tag.id`, `ON DELETE NO ACTION` |

PK — `(reader_id, tag_id)`: a reader cannot have the same tag twice.

**`rating`**

| Column | Type | Constraints |
|---|---|---|
| `reader_id` | `BIGINT` | `NOT NULL`, FK → `reader.id`, `ON DELETE NO ACTION` |
| `book_id` | `BIGINT` | `NOT NULL`, FK → `book.id`, `ON DELETE NO ACTION` |
| `score` | `SMALLINT` | `NOT NULL`, `CHECK (score BETWEEN 0 AND 10)` |

PK — `(reader_id, book_id)`: a reader cannot rate a book twice.

### 3.2. Indexes

In addition to the PKs and the unique indexes from 3.1:

| Index | What for |
|---|---|
| `reader_tag (tag_id, reader_id)` | search: readers with a tag. The PK `(reader_id, tag_id)` starts with `reader_id` and does not help to search by tag |
| `reader (age)` | search: the `minAge` / `maxAge` filter |
| `rating (book_id)` | import: deleting old books (section 5.2) checks the FK `rating.book_id`; without an index it reads the whole `rating` table for each book |
| `book (author_id)`, `book (publisher_id)` | import: deleting old authors and publishers (section 5.2) checks the FK |
| `rating (book_id) INCLUDE (score) WHERE score > 0` | search without a reader filter: the explicit ratings are read from the index only, already ordered by book, and grouped without reading the `rating` table. `EXPLAIN ANALYZE` on the full data: the search without parameters takes ~480 ms without this index and ~260 ms with it |

In search with a reader filter, the ratings of the selected readers are found by the PK `rating (reader_id, book_id)`,
so no extra index is needed for them. `EXPLAIN ANALYZE` of the main scenario (~250 ms on the first run) shows:
`reader_tag (tag_id, reader_id)` for the tags, the PK of `reader` for the age, the PK of `rating` for the ratings.
The import finds books and readers by the unique indexes on `book (isbn)` and `reader (user_id)`.

### 3.3. Relationships

- Author 1 — N books, publisher 1 — N books.
- Reader N — M tags through `reader_tag`. A reader has at least one tag. The database cannot check this, so the
  service checks it when it creates or changes a reader: a reader without tags — `IllegalArgumentException`.
- Reader N — M books through `rating`.

### 3.4. ER diagram

```mermaid
erDiagram
    AUTHOR ||--|{ BOOK : writes
    PUBLISHER ||--|{ BOOK : publishes
    BOOK ||--o{ RATING : receives
    READER ||--o{ RATING : gives
    READER ||--|{ READER_TAG : has
    TAG ||--|{ READER_TAG : labels

    AUTHOR {
        bigint id PK
        text name UK "unique by LOWER(name)"
    }
    PUBLISHER {
        bigint id PK
        text name UK "unique by LOWER(name)"
    }
    BOOK {
        bigint id PK
        varchar isbn UK "ISBN-10 or ASIN, upper case"
        text title
        bigint author_id FK
        bigint publisher_id FK
        smallint publication_year "NULL or 1450..2005"
        text image_url_small
        text image_url_medium
        text image_url_large
    }
    READER {
        bigint id PK
        integer user_id UK "User-ID from dataset"
        smallint age "NULL or 5..100"
    }
    TAG {
        bigint id PK
        text name UK "lower case"
    }
    READER_TAG {
        bigint reader_id PK, FK
        bigint tag_id PK, FK
    }
    RATING {
        bigint reader_id PK, FK
        bigint book_id PK, FK
        smallint score "0 implicit, 1..10 explicit"
    }
```

### 3.5. Why this is 2NF

If we put the three CSV files into one table, the key is `(User-ID, ISBN)`. The problems and how they are solved:

| Problem | Solution |
|---|---|
| `Location` = `"austin, texas, usa"` — several values in one cell (breaks 1NF) | tags: `tag` + `reader_tag` |
| Title, author, year, publisher, URLs depend only on `ISBN` (partial dependency) | table `book` |
| Age and location depend only on `User-ID` (partial dependency) | table `reader` |

Only `score` stays in `rating` — it depends on the whole key `(reader_id, book_id)`.

- **Authors and publishers are separate tables:** one name is repeated in many books; the unique index on
  `LOWER(name)` makes sure that `JOHN GRISHAM` and `John Grisham` are one author.
- **A tag is a separate lookup table:** each name is stored once, search by tag uses an index.
- **Cover URLs are three columns of `book`:** there are exactly three of them, they depend only on `isbn`, a
  separate table would only add an extra JOIN.
- **A reader cannot rate a book twice:** the primary key `rating (reader_id, book_id)`.

## 4. API design

### 4.1. Resources and endpoints

| Resource | Endpoints |
|---|---|
| Book search | `GET /api/v1/books/search` (section 4.2) |
| Book | `GET`, `POST /api/v1/books`; `GET`, `PUT`, `DELETE /api/v1/books/{isbn}` |
| Author | `GET`, `POST /api/v1/authors`; `GET`, `PUT`, `DELETE /api/v1/authors/{id}`; `GET /api/v1/authors/{id}/books` |
| Publisher | `GET`, `POST /api/v1/publishers`; `GET`, `PUT`, `DELETE /api/v1/publishers/{id}`; `GET /api/v1/publishers/{id}/books` |

Details of books, authors and publishers are in section 4.6. The response is JSON, UTF-8.
Access rules: every `GET` and `HEAD` under `/api/v1` is public, including search. `POST`, `PUT`, `PATCH` and `DELETE` under
`/api/v1` need a valid JWT in the `Authorization: Bearer` header. The service only validates the token (OAuth2
resource server); Keycloak issues it. Any other path is denied, except the OpenAPI document, the Swagger UI and the
health check `GET /actuator/health`, which are public. A request with no token or an invalid token gets 401. A valid token gets 403 only for a path outside
`/api/v1` that is not public. There are no roles: any valid token may write. The API is stateless: no session, CSRF protection is off.
The OpenAPI document is at `/v3/api-docs`, the Swagger UI is at `/swagger-ui.html`.

### 4.2. Search scenario

```
GET /api/v1/books/search?minAge=30&maxAge=35&location=austin,texas
```

**Parameters** (all optional)

| Parameter | Value | If not set |
|---|---|---|
| `minAge` | integer, `5`–`100`, inclusive | no lower limit |
| `maxAge` | integer, `5`–`100`, inclusive, `>= minAge` | no upper limit |
| `location` | tags separated by commas, after normalization 1–10 different tags (rules below) | no filter |
| `author` | exact author name, ignoring case, spaces at the ends are trimmed, not blank | no filter |
| `minYear` | integer, `1450`–`2005`, inclusive | no lower limit |
| `maxYear` | integer, `1450`–`2005`, inclusive, `>= minYear` | no upper limit |
| `page` | page number, integer, `>= 0` | `0` |
| `size` | page size, integer, `1`–`100` | `20` |
| `sort` | `property,direction` (rule SEARCH-010) | `averageRating,desc` |

**Rules**

- **SEARCH-001** Unknown parameter (`?foo=1`, `?minage=30` — names are case-sensitive) — `400`, `errors` has `parameter` with its
  name and `message` = `unknown parameter`. Known parameters: `minAge`, `maxAge`, `location`, `author`, `minYear`,
  `maxYear`, `page`, `size`, `sort`. This way a typo in a name does not silently turn into a search without
  a filter.
- **SEARCH-002** A parameter is given twice (`?minAge=30&minAge=40`) — `400`, `message` = `duplicate parameter`.
- **SEARCH-003** `minAge` or `maxAge` is set — readers without age are not included. Not set — they are included.
- **SEARCH-004** `location` — tags are made with the same steps as reader tags in the import, but an invalid part is not dropped,
  it gives `400`: the client gets an error instead of a silent change of the filter:
    1. Split by comma.
    2. For each part: decode HTML entities once, replace U+00A0 with a space, trim spaces at the ends, replace
       several spaces with one, lower case, remove characters that are not letters or digits from the ends.
    3. A part is invalid if it is empty (`austin,,texas`, `location=`), has no letters (`75300`, `***`) or is a
       placeholder (`n/a`, `na`, `none`, `unknown`, `xxx`). At least one invalid part — `400`.
    4. Split each part by `/`. For each piece: trim spaces at the ends, remove characters that are not letters or
       digits from the ends. Drop the piece if it is empty, has no letters, has one letter or is a placeholder
       (`n/a`, `na`, `none`, `unknown`, `xxx`). If no pieces are left from a part (`location=a,texas`) — `400`:
       otherwise the search would silently use only `texas`, which is wider than the client asked for.
    5. Remove duplicate tags.
    6. No tags are left (`location=a`) or more than 10 tags — `400`.

  | `location` | Tags |
  |---|---|
  | `Austin, TEXAS` | `austin`, `texas` |
  | `Ferrol/Spain` | `ferrol`, `spain` |
  | `paris/na` | `paris` |
  | `austin,,texas` | `400` |
  | `n/a` | `400` |
  | `a,texas` | `400` |
  | `a` | `400` |

  **SEARCH-005** The search finds readers who have **all** the tags: for `austin,texas` — **both** `austin` **and** `texas`. A
  reader with only `texas` does not match. A tag that is not in the database — `200` with an empty `content`.
- **SEARCH-006** Only explicit ratings (`1`–`10`) are counted, the rating `0` is not counted.
- **SEARCH-007** A book is included in the result if it has **at least 2** explicit ratings from the selected readers. Why 2: 70% of
  books (129,488 of 185,842) have exactly one explicit rating, so with a limit of 1 the top of the list is books with
  a single "10". A limit of 3 is too high for small groups: in the main scenario (~100 readers, ~220 ratings) no
  book has 3 ratings, and 8 books have 2 ratings.
- **SEARCH-008** Without any parameters — top books among all readers, the first page.
- **SEARCH-012** `author` — only books of this author are counted. An author that does not exist — `200` with an empty
  `content`. `minYear` or `maxYear` is set — books without `publicationYear` are not included. Not set — they are
  included. Age, location, author and year filters work together (all of them must match).

**Result item**

```json
{
  "isbn": "0439136350",
  "title": "Harry Potter and the Prisoner of Azkaban (Book 3)",
  "author": "J. K. Rowling",
  "publisher": "Scholastic",
  "publicationYear": 1999,
  "imageUrlSmall": "http://images.amazon.com/images/P/0439136350.01.THUMBZZZ.jpg",
  "imageUrlMedium": "http://images.amazon.com/images/P/0439136350.01.MZZZZZZZ.jpg",
  "imageUrlLarge": "http://images.amazon.com/images/P/0439136350.01.LZZZZZZZ.jpg",
  "averageRating": 9.5,
  "ratingsCount": 2
}
```

- **SEARCH-009** `averageRating` — the average explicit rating from the selected readers, rounded HALF_UP to 2 decimal places
  (`9.335` → `9.34`, `9.3333` → `9.33`). It is calculated in SQL: `ROUND(AVG(score), 2)`. In JSON it is a number.
- `ratingsCount` — the number of these ratings.
- `publicationYear` — `null` if the year is unknown.

### 4.3. Pagination and sorting

Every list endpoint (the search, the lists of books, authors and publishers, the books of an author or a publisher)
takes `page`, `size` and `sort` and returns the envelope below. `page` is an integer `>= 0`, default `0`; `size` is an integer
`1`–`100`, default `20`. The allowed `sort` properties and the default sort of each endpoint are in rule SEARCH-010
(search) and in the endpoint table of section 4.6 (other lists).

- **SEARCH-010** Default sorting: rounded `averageRating` (the same value as in the response) descending, then
  `ratingsCount` descending, then `isbn` ascending (so that the order is stable). The `sort` parameter changes the
  first key: `averageRating`, `ratingsCount`, `title`, `publicationYear` or `isbn`, with `asc` or `desc` (`sort=title,asc`;
  without a direction — `asc`; any other property or direction — `400`). After the chosen key the order continues with
  the default keys that are not used yet (`averageRating` desc, `ratingsCount` desc, `isbn` asc). A book without
  `publicationYear` is last in both directions.
- Sorting by `averageRating` uses the rounded value: books with the same visible `averageRating` are always ordered by
  `ratingsCount`. With the exact value, a book with `9.3349` (2 ratings) would be above a book with `9.3333`
  (15 ratings), although both show `9.33`.
- **SEARCH-011** A page outside the result — `200` with an empty `content`.

```json
{
  "content": [ { "isbn": "0439136350", "...": "..." } ],
  "page": { "number": 0, "size": 20, "totalElements": 205, "totalPages": 11 }
}
```

### 4.4. Error format

Problem Details (RFC 9457), `Content-Type: application/problem+json`. The field `type` is not written: when it is
absent, it is `about:blank` (RFC 9457). Messages are always in English.

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Request is invalid",
  "instance": "/api/v1/books/search",
  "errors": [
    { "parameter": "minAge", "message": "must be less than or equal to maxAge" }
  ]
}
```

| Status | When |
|---|---|
| `400` | Invalid, unknown or repeated parameter, invalid or unreadable body, invalid value of `sort` (`errors` — all such parameters or fields) |
| `401` | `POST`, `PUT`, `PATCH` or `DELETE` without a token or with an invalid token; any request with an invalid token, also a public `GET`. Header `WWW-Authenticate: Bearer` |
| `404` | Unknown path, or the book, author or publisher does not exist |
| `405` | The method is not allowed for the path (`POST /api/v1/books/search`), header `Allow` has the allowed methods |
| `409` | The request breaks uniqueness or a link (section 4.6) |
| `500` | Server error, no stack trace in the response |

All errors (`400`, `401`, `404`, `405`, `409`, `500`) use the Problem Details format above; `errors` is only in
`400`. The `detail` of `404`, `405`, `409` says what happened (`Book 0439136350 not found`); the `detail` of `500` is
the same for every error and has no internal information.

### 4.5. Slug

Slugs are not used. A book is identified by its ISBN: it is unique, it does not change between imports, and it has
only `0-9` and `A-Z`. An author and a publisher are identified by `id`: it does not change between imports
(section 5.2).

### 4.6. Books, authors and publishers

All bodies are JSON. A request with an invalid body or with a field that fails a rule below — `400`, `errors` has one
item for every invalid field (`parameter` is the field name). Response bodies are DTOs, never JPA entities.

**Author and publisher** (the same fields and rules)

| Field | Request | Response | Rule |
|---|---|---|---|
| `id` | no | yes | generated by the database |
| `name` | yes | yes | not blank, up to 500 characters, spaces at the ends are trimmed |

**Book**

| Field | Request | Response | Rule |
|---|---|---|---|
| `isbn` | only in `POST` | yes | 10 characters, `^([0-9]{9}[0-9X]|B[0-9A-Z]{9})$` |
| `title` | yes | yes | not blank, up to 1000 characters |
| `author` | yes | yes | author name, not blank, up to 500 characters |
| `publisher` | yes | yes | publisher name, not blank, up to 500 characters |
| `publicationYear` | yes | yes | integer `1450`–`2005` or `null` (unknown) |
| `imageUrlSmall`, `imageUrlMedium`, `imageUrlLarge` | yes | yes | starts with `http://` or `https://`, up to 1000 characters |

If the author or the publisher of a book does not exist (names are compared ignoring case), it is created.

**Endpoints**

| Method | Endpoint | Success | Description |
|---|---|---|---|
| `GET` | `/api/v1/books` | `200` page | list of books; `sort`: `isbn`, `title`, `publicationYear`, default `isbn,asc` |
| `GET` | `/api/v1/books/{isbn}` | `200` | one book |
| `POST` | `/api/v1/books` | `201` + `Location: /api/v1/books/{isbn}` | create a book |
| `PUT` | `/api/v1/books/{isbn}` | `200` | replace all fields of a book (the body has no `isbn`) |
| `DELETE` | `/api/v1/books/{isbn}` | `204` | delete a book |
| `GET` | `/api/v1/authors` | `200` page | list of authors; `sort`: `id`, `name`, default `name,asc` |
| `GET` | `/api/v1/authors/{id}` | `200` | one author |
| `GET` | `/api/v1/authors/{id}/books` | `200` page | books of the author; same `sort` as the list of books |
| `POST` | `/api/v1/authors` | `201` + `Location: /api/v1/authors/{id}` | create an author |
| `PUT` | `/api/v1/authors/{id}` | `200` | rename an author |
| `DELETE` | `/api/v1/authors/{id}` | `204` | delete an author |
| `GET` | `/api/v1/publishers` | `200` page | list of publishers; `sort`: `id`, `name`, default `name,asc` |
| `GET` | `/api/v1/publishers/{id}` | `200` | one publisher |
| `GET` | `/api/v1/publishers/{id}/books` | `200` page | books of the publisher; same `sort` as the list of books |
| `POST` | `/api/v1/publishers` | `201` + `Location: /api/v1/publishers/{id}` | create a publisher |
| `PUT` | `/api/v1/publishers/{id}` | `200` | rename a publisher |
| `DELETE` | `/api/v1/publishers/{id}` | `204` | delete a publisher |

**Rules**

- **API-001** A book, an author or a publisher that does not exist (`GET`, `PUT`, `DELETE`, and the `books` of an author
  or a publisher) — `404`. A path `id` that is not a number — `400`.
- **API-002** `409` when a request breaks uniqueness or a link:
    - `POST` of a book with an ISBN that already exists;
    - `POST` or `PUT` of an author or a publisher with a name that another author or publisher already has (names are
      compared ignoring case);
    - `DELETE` of an author or a publisher that still has books;
    - `DELETE` of a book that still has ratings.
- **API-003** Lists use the page envelope and the `page`, `size`, `sort` parameters of section 4.3. `sort` has one
  property and an optional direction, `property,asc` or `property,desc`; without a direction it is `asc`.
- **API-004** The list endpoints and the search reject an unknown or a repeated query parameter with `400` (same
  messages as in the search rules).
- **API-005** The import (section 5.2) removes records that are not in the CSV files. A book, an author or a
  publisher created through the API stays in the database until the next import.

### 4.7. API documentation

- The OpenAPI 3 document (`/v3/api-docs`) describes every endpoint of `/api/v1`: parameters with examples, request
  and response bodies, and the error responses `400`, `401`, `404`, `409` in the format of section 4.4. Every
  endpoint lists only the statuses that it can really return.
- The security scheme `bearerAuth` (HTTP bearer, JWT) is defined once. `POST`, `PUT` and `DELETE` have it as a
  security requirement; `GET` endpoints do not.
- The Swagger UI (`/swagger-ui.html`) can send every request; the Authorize button takes a token from Keycloak.
- The document and the Swagger UI are public in every environment: every `GET` of the API is public anyway, the
  document has no secrets, and a write request still needs a token from Keycloak.
- A Postman collection of all endpoints is in `docs/`, with a request that gets a token and an authorized request.

## 5. Non-functional requirements

### 5.1. Import speed

- A full import of the three files, including writing `rejected-*.csv`, — **no longer than 10 minutes**.
- How we measure: the import writes to the log the start time, the end time and the duration of the whole import.
  We take this duration.
- The limit is for both cases: import into an empty database and a repeated import into a full one.
- Measurement conditions: PostgreSQL in Docker Compose, the developer's machine.

**IMPORT-014** Insert technique: batched `INSERT` through JDBC with the driver option `reWriteBatchedInserts=true`.

- The import reads a file row by row, cleans the row, and adds the valid rows with `PreparedStatement.addBatch()`
  into temporary staging tables (they live until the end of the transaction). Every 5,000 rows the batch is sent with
  `executeBatch()`. The driver option turns a batch into a few `INSERT ... VALUES (...), (...), ...` statements.
  Then one set-based SQL statement per table moves the rows from the staging table to the real one:
  `INSERT ... SELECT ... ON CONFLICT DO UPDATE` (the upsert of section 5.2), and one `DELETE` per table removes the
  records that are not in the staging tables.
- Why it is fast: the database gets thousands of rows in one statement and does not wait for an answer after each
  row. The import of 1.7 million rows (271,000 books, 279,000 readers, 1,150,000 ratings, plus tags and links) does
  not make 1.7 million round trips, as a `save()` call in a loop does. It also does not use Hibernate: no entities in
  memory, no dirty checking.
- The option is set in the datasource URL in `application.yaml`. Without it the import still works, but the driver
  sends every row as a separate statement; on `books.csv` this was about 30% slower for loading the staging table.
  A database URL that is set by an environment variable must have the option too.
- Why not `COPY`: it is the fastest way to load rows into PostgreSQL, but it needs the classes of the PostgreSQL
  driver (not standard JDBC) and its own text format for every value. The batched `INSERT` is plain JDBC, and
  most of the time of the import is spent when the rows are moved from the staging tables to the real tables
  (indexes and foreign keys), where the way of loading does not matter.
- The `id`s are given by the database (`DEFAULT nextval(...)`) in `INSERT ... SELECT`. The step 50 of the sequences
  (section 3.1) is used by the services (CRUD, tests) and does not matter for the import.

### 5.2. Import idempotency

Running the import again on the same files gives the same database and the same report. No duplicates appear.

The import runs in one transaction:

1. **Upsert** each record that passed the rules of section 2: if the record exists — update it, if not — add it.

   | Table | Record is found by | What is updated |
   |---|---|---|
   | `book` | `isbn` | all columns except `id` |
   | `author`, `publisher` | `LOWER(name)` | `name` |
   | `reader` | `user_id` | `age` |
   | `tag` | `name` | — |
   | `reader_tag` | `(reader_id, tag_id)` | — |
   | `rating` | `(reader_id, book_id)` | `score` |

2. The keys of all records from step 1 are written to temporary tables (they live only until the end of the
   transaction).
3. From each table, records whose keys are not in the temporary table are deleted: they are not in the CSV, or they
   do not pass the rules now.

Results:

- after each import, the database has exactly what passed the current rules;
- search works during the import and sees the old data until the transaction ends;
- the `id`s of authors, publishers, books, readers and tags do not change between imports;
- if the import fails, the transaction is rolled back, and the database stays as it was before the run.

### 5.3. Search response time

- On the full data, `GET /api/v1/books/search` responds in **no more than 1 second** (95th percentile).
- How we measure: after the import, 20 requests in a row after one warm-up request. The application runs on the
  developer's machine, PostgreSQL in Docker Compose. Requests:
    - main scenario: `?minAge=30&maxAge=35&location=austin,texas`;
    - without parameters.
- Indexes for search — section 3.2. For each request from the measurement, we check `EXPLAIN ANALYZE`: the filters
  by tag and age use indexes. If the requirement is not met, a new index is added with a new Flyway migration and
  added to 3.2.

## 6. Tech stack and constraints

| Component | Version |
|---|---|
| Java | 25 (LTS) |
| Spring Boot | 4.x (now 4.2.0) |
| Spring Web (`spring-boot-starter-webmvc`) | from Spring Boot |
| Spring Data JPA | from Spring Boot |
| Flyway | from Spring Boot |
| springdoc (`springdoc-openapi-starter-webmvc-ui`) | 3.x, version set explicitly (not managed by Spring Boot) |
| PostgreSQL | 17, in Docker Compose |
| Spring Boot Actuator | from Spring Boot, only the health check |
| Keycloak | 26, in Docker Compose |
| Docker | multi-stage `Dockerfile` of the application, Docker Compose for the application, PostgreSQL and Keycloak |
| Maven | project build |

Constraints:

- The database schema is created only by Flyway migrations. Hibernate only checks that the entities match the
  schema (`spring.jpa.hibernate.ddl-auto: validate`) and never changes it.
- The dataset (books, authors, publishers, readers, ratings) gets into the database through the CSV import. The API
  can also create, change and delete books, authors and publishers (section 4.6).
- The application, PostgreSQL and Keycloak run in Docker Compose (`docker-compose.yml`). `docker compose up` on a
  clean machine (only Docker and git) starts all of them: the database starts, then Keycloak, then the application,
  which applies the Flyway migrations. Each service has a health check, and a service starts only when the services
  it needs are healthy.
- The image of the application is built by a multi-stage `Dockerfile`: JDK 25 and Maven build the jar, the runtime
  image has only a JRE and the jar. The application runs as a non-root user. The image has no dataset, no secrets
  and no build output except the jar.
- The application can also run on the developer's machine (`mvn spring-boot:run` or `java -jar`), with PostgreSQL
  and Keycloak in Docker Compose.
- All configuration that differs between environments (database host, port, name, user and password, Keycloak
  admin, client secret and URL, ports on the host) comes from environment variables. `docker-compose.yml` and
  `application.yaml` have no passwords, secrets or hosts written in them; `application.yaml` has only defaults for the
  developer's machine (`localhost`) and no default for a password or secret.
- The real values are in `.env` (in `.gitignore`, never committed). `.env.example` is committed: it has every key
  with a placeholder value and a comment.
- The issuer of the tokens is the URL of Keycloak seen from the host (`KEYCLOAK_URL`), the same for a token from the
  host and from the Docker network. The application reads the public keys of Keycloak through the Docker network.

## 7. Out of scope

**API**

- Endpoints for readers, ratings and tags: the API has only books, authors and publishers.
- Writing readers, ratings and tags through the API.
- Slugs in URLs: books are identified by ISBN, authors and publishers by `id`.
- User roles: any valid JWT may write.
- UI.

**Recommendations**

- Personal recommendations and ML models (similar readers, similar books).
- Weighted rating (Bayesian average, etc.): the rating is a simple average of explicit ratings.
- A parameter for the minimum number of ratings: the limit is fixed, 2 explicit ratings.
- Search by title or publisher. Search by author is only an exact name filter (`author` parameter).

**Data**

- Import through the API or on a schedule: the import is started manually.
- Automatic fixing of rejected rows: they are checked manually from `rejected-*.csv`.
- Fixing logical mistakes in locations (`moscow, yukon territory, russia`).
- Checking the ISBN check digit and converting ISBN-10 to ISBN-13.
- Checking that cover URLs work.
- Storing the original `Location` string and the original spellings of authors and publishers.

**Infrastructure**

- Caching search results.
- Deploying to the cloud, monitoring, scaling.
