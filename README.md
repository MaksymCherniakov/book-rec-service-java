# Book Recommendation Service

A REST API that recommends books by the ratings of a group of readers (age and location), based on the Books dataset
(Kaggle, Amazon). The product spec — domain model, data cleaning rules, API — is in [SPEC.md](SPEC.md).

**Status (task 5.5):** the persistence layer (Flyway schema, JPA entities, repositories, services with CRUD), the CSV
import of the dataset and the REST API: search for the top books by age and location, CRUD for books, authors and
publishers (see [API](#api)). Reading is public, changing data needs a JWT from Keycloak (see [Security](#security)).

## Requirements

- Java 25
- Maven
- Docker (PostgreSQL and Keycloak run in Docker Compose)

## Running

The database user and password are not stored in the repository. Create a `.env` file in the project root (it is
in `.gitignore`):

```
DB_USERNAME=bookrec
DB_PASSWORD=bookrec
KEYCLOAK_ADMIN=admin
KEYCLOAK_ADMIN_PASSWORD=<choose a password>
KEYCLOAK_CLIENT_SECRET=<choose a secret>
```

The three `KEYCLOAK_*` values are yours to choose: the admin of the Keycloak console and the secret of the API client
(see [Security](#security)).

Docker Compose reads `.env` by itself, the application imports it (`spring.config.import` in `application.yaml`).
Environment variables with the same names override it.

Start PostgreSQL 17 (database `bookrec`, port `5432`) and Keycloak (port `8180`):

```shell
docker compose up -d
```

Start the application:

```shell
mvn spring-boot:run
```

At startup Flyway applies the migrations from `src/main/resources/db/migration`. Hibernate only checks that the
entities match the schema (`spring.jpa.hibernate.ddl-auto: validate`) and never changes it.

The application also starts `docker compose up` by itself (`spring-boot-docker-compose`) and leaves PostgreSQL and
Keycloak running when it stops.

## Importing the dataset

The data gets into the database only through the CSV import. The cleaning rules for every column are in
[SPEC.md](SPEC.md), section 2.

### 1. Get the files

The import reads three files of the Books dataset from Kaggle (Amazon books): `books.csv`, `users.csv` and
`ratings.csv` (separator `;`, values in quotes). They are not stored in the repository (`data/` is in `.gitignore`).
Download them and put them into the `data` folder in the project root, or into another folder and set it in
`app.import.input-dir`.

| File | Rows | Encoding |
|---|---|---|
| `books.csv` | 271,379 | UTF-8 |
| `users.csv` | 278,858 | ISO-8859-1 |
| `ratings.csv` | 1,149,780 | ISO-8859-1 |

### 2. Run the import

PostgreSQL must be running (`docker compose up -d`, the `.env` file as in [Running](#running)). Build the jar and start
it with the `--import` argument:

```shell
mvn -DskipTests package
java -jar target/book-rec-service-0.0.1-SNAPSHOT.jar --import
```

Start the jar, not `mvn spring-boot:run`: on the same data the import ran about 4 times slower with Maven. In IntelliJ
IDEA add `--import` to `Program arguments` of the run configuration.

- Without `--import` there is no import.
- The import starts after the web server has started, and the application keeps working after it. Press `Ctrl+C` to
  stop it.
- Settings (`application.yaml`): `app.import.input-dir` (default `./data`), `app.import.rejected-dir` (default
  `./rejected`) and `app.import.show-log-info` (default `false`, see [Report](#3-report)). Any of them can be set with an
  argument, for example `--app.import.input-dir=./other-data`.
- If one of the three files is missing or has a wrong header, the import does not start and the log has an `ERROR` with the
  file name.
- The import runs in one transaction. If it fails, the log has an `ERROR` and the database stays as it was.
- The import is idempotent: a second run on the same files gives the same data, with no duplicates, and the `id`s do
  not change. Rows that are in the database but not in the files are deleted.

The order is books (authors, publishers, books), then users (tags, readers, links between readers and tags), then
ratings. Every file is read row by row, the valid rows go in batches (5,000 rows) into temporary tables, and then one
`INSERT ... ON CONFLICT` statement per table moves them to the real tables. The reasons for this are in SPEC.md,
section 5.1.

### 3. Report

Rows that do not pass the rules are not imported. They are written to `rejected/rejected-books.csv`,
`rejected-users.csv` and `rejected-ratings.csv` (UTF-8, separator `;`, overwritten on every run). Every file has the
columns of the input file and one more column `Error` with the reason, its description, the line number and the column
and value that caused it.

While a file is read, the log has a line every 5% of the file:

```
books.csv (file 1 of 3): 5% read, rows processed 13765
```

When a file is finished, the log has the line `========== finish import books.csv ==========` and the report of the
file as JSON. After the last file the log has one more JSON with the time of every file and the total time. The
messages about single rows (`ERROR` for a rejected row, `INFO` for a corrected value) are off by default. Add
`--app.import.show-log-info=true` (or `app.import.show-log-info: true` in `application.yaml`) to show them.

The result of the run on the full files (PostgreSQL 17 in Docker Compose, the developer's machine):

| File | Read | Imported | Rejected (`ERROR`) | Corrected values (`INFO`) |
|---|---|---|---|---|
| `books.csv` | 271,379 | 271,061 | 318: duplicate isbn 315, invalid isbn 3 | `Year-Of-Publication -> NULL` 4,640 |
| `users.csv` | 278,858 | 278,763 | 95: no tags 95 | `Age -> NULL` 1,247, `Location -> part dropped` 19,666 |
| `ratings.csv` | 1,149,780 | 1,020,303 | 129,477: unknown isbn 105,809, unknown user 13,667, invalid isbn 9,993, duplicate rating 8 | — |

In the database after the import: 271,061 books, 97,681 authors, 16,557 publishers, 278,763 readers, 36,521 tags,
796,580 links between readers and tags, 1,020,303 ratings.

| File | Import into an empty database | Repeated import |
|---|---|---|
| `books.csv` | 0:00:19 | 0:00:13 |
| `users.csv` | 0:00:27 | 0:00:13 |
| `ratings.csv` | 0:00:31 | 0:00:14 |
| Total (with deleting the rows that are not in the files) | **0:01:25** | **0:00:47** |

The limit is 10 minutes (SPEC.md, section 5.1). The report of one file in the log looks like this:

```json
{
  "file" : "users.csv",
  "duration" : "0:00:27",
  "read" : 278858,
  "imported" : 278763,
  "errors" : {
    "total" : 95,
    "byReason" : {
      "no tags" : 95
    }
  },
  "infos" : {
    "total" : 20913,
    "byColumn" : {
      "Age -> NULL" : 1247,
      "Location -> part dropped" : 19666
    }
  }
}
```

## API

Start the application (`mvn spring-boot:run`) and open the Swagger UI at `http://localhost:8080/swagger-ui.html`
(the OpenAPI document is at `/v3/api-docs`). The full contract — parameters, rules, statuses, errors — is in SPEC.md,
section 4.

```
GET /api/v1/books/search?minAge=30&maxAge=35&location=austin,texas
```

### Swagger UI

Every endpoint has its parameters with examples, its request and response bodies, and the error responses it can
return (`400`, `401`, `404`, `409`, as Problem Details). The endpoints that change data (`POST`, `PUT`, `DELETE`) have a
lock icon: they need a token.

To send a write request from the Swagger UI:

1. Get a token as described in the section "Security" below (the field `access_token` of the answer).
2. Press **Authorize** (top right), paste only the token, without the word `Bearer`, and press **Authorize** again.
3. Open an endpoint, press **Try it out** and **Execute**. The UI sends the header `Authorization: Bearer ...`.

A token lives for 5 minutes (the default of Keycloak). When a write request gets `401`, get a new token and authorize
again.

The Swagger UI and `/v3/api-docs` are public in every environment. Every `GET` of the API is public anyway, the
document has no secrets (only the description of the API), and a write request still needs a token from Keycloak.
Closing them in production would not protect any data; if you need to hide them, set
`springdoc.api-docs.enabled=false` and `springdoc.swagger-ui.enabled=false` for that environment.

### Postman

The collection `docs/book-rec-service.postman_collection.json` has all the endpoints. Import it into Postman, set the
collection variable `clientSecret` (the value of `KEYCLOAK_CLIENT_SECRET` from `.env`), run **Auth / Get token** (it
saves the token in the variable `accessToken`), then run any request. `POST`, `PUT` and `DELETE` use the token; `GET`
requests need none. **Books / Create a book (authorized)** is the example of a request with the token.

- `books` (`/{isbn}`), `authors` and `publishers` (`/{id}`): `GET` list and one, `POST` (`201` + `Location`), `PUT`,
  `DELETE` (`204`); `GET /api/v1/authors/{id}/books` and `GET /api/v1/publishers/{id}/books`.
- Every list takes `page`, `size` and `sort` (`property,asc|desc`) and returns `{content, page}`.
- Errors are RFC 9457 Problem Details (`application/problem+json`), without stack traces.

How search works: one aggregating SQL query (`BookSearchRepository`). The database selects the explicit ratings
(`1`–`10`; `0` is not counted) of the readers with the age and **all** the tags, groups them by book, keeps books with
at least 2 such ratings, and sorts by the rounded average. A book with a single rating `10` is not in the result,
because of the threshold of 2 ratings.

Indexes: `reader_tag (tag_id, reader_id)`, `reader (age)`, the PK of `rating (reader_id, book_id)` and the index
`rating (book_id) INCLUDE (score) WHERE score > 0` from migration `V3`. How they were checked: `EXPLAIN ANALYZE` of the
query on the full data (1.0 million ratings). The main scenario uses the tag index, the PK of `reader` and the PK of
`rating`, ~250 ms on the first run and ~30 ms later. Search without parameters reads all ratings: ~480 ms without the V3
index and ~260 ms with it (Index Only Scan). An invalid request, for example `minAge=35&maxAge=30`, gets `400` with
`errors: [{"parameter": "minAge", "message": "must be less than or equal to maxAge"}]`.

## Security

The service is an OAuth2 resource server: it has no login pages and does not issue tokens. Keycloak (the identity
provider, in `docker-compose.yml`) authenticates the client and issues a JWT; the service only checks the token. It
reads the public keys from `jwk-set-uri`, verifies the signature, the expiry and the issuer (`issuer-uri`), both in
`application.yaml`. The realm `bookrec` with the client `book-rec-client` is in `keycloak/realm-export.json` and is
imported when Keycloak starts. The client secret is not in the file: the file has the placeholder
`${KEYCLOAK_CLIENT_SECRET}`, filled from `.env`.

| Request | Without a token | With a valid token |
|---|---|---|
| `GET` and `HEAD /api/v1/**` (including search), Swagger UI, `/v3/api-docs` | `200` | `200` |
| `POST`, `PUT`, `PATCH`, `DELETE /api/v1/**` | `401` | `2xx` |
| any other path | `401` | `403` |

A bad, expired or forged token gets `401` on every path. CSRF protection is off on purpose: the API is stateless (no
session, no cookies), the client sends the token in the `Authorization` header by itself, so a browser cannot be made
to send it from another site.

Get a token (client credentials; run `docker compose up -d` first, `KEYCLOAK_CLIENT_SECRET` is the value from `.env`):

```shell
curl -s -X POST http://localhost:8180/realms/bookrec/protocol/openid-connect/token \
  -d grant_type=client_credentials \
  -d client_id=book-rec-client \
  -d client_secret=$KEYCLOAK_CLIENT_SECRET
```

The answer has the field `access_token`. Call a protected endpoint with it:

```shell
curl -i -X POST http://localhost:8080/api/v1/publishers \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "Example Press"}'
```

The same request without the `Authorization` header gets `401`.

## Tests

```shell
docker compose up -d
mvn clean package
```

The build runs all tests. The database tests use the database from `application.yaml` (the Docker Compose one), so
PostgreSQL must be running. Every test runs in a transaction that is rolled back, so the tests leave no data.

The tests expect that the tables are empty of the dataset. If the dataset is already imported, the database tests of the
services and repositories fail on unique keys (for example the author `John Grisham`). Empty the tables before the build:

```shell
docker compose exec postgres psql -U bookrec -d bookrec -c "TRUNCATE rating, reader_tag, book, reader, tag, author, publisher"
```

The import tests (`importer` package) use small files from `src/test/resources/fixtures/import` and work on both an
empty and a full database.

In GitLab CI (`.gitlab-ci.yml`) the `SPRING_DATASOURCE_*` variables point the tests to the `postgres` service of the
pipeline.

What is tested (the rule from task 5.2: everything that has logic):

- `DatabaseConstraintsTest` — every constraint from SPEC 3.1 rejects invalid data;
- repository tests — custom `@Query` methods;
- service tests — methods with conditions or several repository calls, against a real database;
- controller tests (`@WebMvcTest`, mocked services) — success and error answers of every endpoint;
- `BookSearchServiceTest` — the search on a small controlled set of readers (the tags and names of the test data are
  not in the dataset, so it works with a full database too).

## Database schema

| Table | Key | What it stores |
|---|---|---|
| `book` | `id` | ISBN (ISBN-10 or ASIN, unique), title, author, publisher, year (`NULL` if unknown), cover URLs |
| `author`, `publisher` | `id` | name, unique ignoring case |
| `reader` | `id` | `User-ID` from the dataset (unique), age (`NULL` if unknown) |
| `tag` | `id` | location part in lower case, unique |
| `reader_tag` | `(reader_id, tag_id)` | tags of a reader |
| `rating` | `(reader_id, book_id)` | score `0`–`10`, one per reader and book |

Every `id` is generated by the database from a sequence with the step 50, so the application can write records in
batches. ISBN and `User-ID` from the dataset are ordinary unique columns.

The constraints, indexes and the reasons for this model (2NF) are in SPEC.md, section 3.

## Project structure

```
src/main/java/com/example/bookrecservice
├── api          REST API
│   ├── model        JPA entities
│   ├── repository   Spring Data repositories
│   ├── service      business logic and transactions, returns DTOs
│   ├── mapper       entity to DTO mapping
│   ├── controller   REST controllers: only HTTP, no logic
│   ├── config       error handling (Problem Details), OpenAPI, parameter checks
│   └── dto          records that services accept and return
├── config       import settings (shared)
├── model        database limits used by the API and the import (shared)
└── importer     CSV import of the dataset
    ├── csv      streaming CSV reader, the columns of the three files
    ├── clean    cleaning rules for the values (SPEC.md, section 2)
    ├── report   progress, report of a file, rejected rows
    └── db       batched inserts and SQL statements
src/main/resources/db/migration   Flyway migrations
```
