# Book Recommendation Service

A REST API that recommends books by the ratings of a group of readers (age and location), based on the Books dataset
(Kaggle, Amazon: 271 thousand books, 279 thousand readers, 1.1 million ratings). The product spec — domain model, data
cleaning rules, API — is in [SPEC.md](SPEC.md).

```
GET /api/v1/books/search?minAge=30&maxAge=35&location=austin,texas
```

returns the best rated books among readers aged 30–35 from Austin, Texas.

- **Search** for the top books of a group of readers: one aggregating SQL query, ~30 ms on the full data.
- **CRUD** for books, authors and publishers, pages and sorting, errors as RFC 9457 Problem Details.
- **CSV import** of the dataset with data cleaning, a report and the rejected rows, idempotent, ~1.5 minutes.
- **Security**: reading is public, changing data needs a JWT from Keycloak (OAuth2 resource server).
- **OpenAPI** document and Swagger UI, a Postman collection.
- **Docker**: one `docker compose up` starts the application, PostgreSQL and Keycloak.

![Swagger UI](docs/swagger-ui.png)

## Architecture

```
            host                          Docker Compose network
 ┌──────────────────────┐     ┌───────────────────────────────────────────────────┐
 │ client (curl,        │     │  ┌─────────────┐  JDBC   ┌──────────────────────┐ │
 │ Swagger UI, Postman) ├─────┼─►│     app     ├────────►│ postgres (17)        │ │
 │                      │8080 │  │ Spring Boot │         │ volume pgdata        │ │
 │                      │     │  └──────┬──────┘         └──────────────────────┘ │
 │                      │     │         │ public keys (JWKS)        ▲             │
 │                      │     │         ▼                           │ JDBC        │
 │                      │8180 │  ┌─────────────┐         ┌──────────┴───────────┐ │
 │  token request ──────┼─────┼─►│  keycloak   │         │ import (profile)     │ │
 │                      │     │  │ realm       │         │ ./data → /data       │ │
 └──────────────────────┘     │  │ bookrec     │         │ ./rejected→/rejected │ │
                              │  └─────────────┘         └──────────────────────┘ │
                              └───────────────────────────────────────────────────┘
```

- `app` — the REST API. Layers: controller (only HTTP) → service (logic, transactions, DTOs) → repository (Spring Data
  JPA, SQL) → PostgreSQL. Flyway creates the schema at startup, Hibernate only validates it.
- `postgres` — the database, its data is in the volume `pgdata`.
- `keycloak` — issues the tokens (client credentials). The realm is imported from `keycloak/realm-export.json`.
- `import` — a one-off container from the same image: it runs the CSV import and stops.

| Part | Technology |
|---|---|
| Language, framework | Java 25, Spring Boot 4.2 (Spring MVC, Spring Data JPA, Spring Security, Actuator) |
| Database | PostgreSQL 17, Flyway migrations |
| Security | OAuth2 resource server (JWT), Keycloak 26 |
| API documentation | springdoc-openapi 3 (OpenAPI 3.1, Swagger UI) |
| Mapping, CSV | MapStruct, Apache Commons CSV |
| Build, run | Maven, Docker (multi-stage `Dockerfile`), Docker Compose |
| Tests | JUnit 5, Mockito, MockMvc, Spring Security Test |

## Quick start (Docker)

You need only Docker (with Docker Compose) and git.

1. Clone the repository and create `.env` from the template:

   ```shell
   git clone git@git.foxminded.ua:foxstudent109220/book-rec-service.git
   cd book-rec-service
   cp .env.example .env
   ```

   Open `.env` and replace every `<...>` value: the database password, the Keycloak admin password and the client
   secret. Choose them yourself; `.env` is in `.gitignore` and is never committed.

2. Build the image and start everything:

   ```shell
   docker compose up -d --build
   docker compose ps
   ```

   PostgreSQL starts first, then Keycloak, then the application, which applies the Flyway migrations. After about a
   minute all three services are `healthy`.

   - API and Swagger UI: http://localhost:8080/swagger-ui.html
   - health check: http://localhost:8080/actuator/health
   - Keycloak console: http://localhost:8180/admin (`KEYCLOAK_ADMIN` / `KEYCLOAK_ADMIN_PASSWORD`)

3. Import the dataset. Download `books.csv`, `users.csv` and `ratings.csv` (see
   [Get the files](#1-get-the-files)) into the `data` folder, then:

   ```shell
   mkdir -p rejected
   docker compose --profile import run --rm import
   ```

   The container runs the import (about 2 minutes) and stops; the report is in its log, the rejected rows are in
   `rejected/`. The numbers must be as in [Report](#3-report).

4. Try the API:

   ```shell
   # public: search
   curl "http://localhost:8080/api/v1/books/search?minAge=30&maxAge=35&location=austin,texas&size=5"

   # a token (KEYCLOAK_CLIENT_SECRET from .env)
   . ./.env
   TOKEN=$(curl -s -X POST http://localhost:8180/realms/bookrec/protocol/openid-connect/token \
     -d grant_type=client_credentials -d client_id=book-rec-client -d client_secret=$KEYCLOAK_CLIENT_SECRET \
     | sed -E 's/.*"access_token":"([^"]+)".*/\1/')

   # protected: 201 with the token, 401 without it
   curl -i -X POST http://localhost:8080/api/v1/publishers \
     -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{"name": "Example Press"}'
   ```

Stop with `docker compose down` (the data stays in the volume `pgdata`); `docker compose down -v` deletes the data too.

## Docker

### The image

The `Dockerfile` has two stages:

1. **build** — `maven:3-eclipse-temurin-25` (JDK 25 and Maven). `pom.xml` is copied first and the dependencies are
   downloaded in their own layer, then the code is copied and built. A change in the code does not download the
   dependencies again.
2. **runtime** — `eclipse-temurin:25-jre-alpine`: only a JRE and the jar. The application runs as the non-root user
   `app`.

The build stage image is 1.53 GB, the final image is **445 MB** (140 MB compressed), about 3.5 times smaller. A
single-stage image would ship the JDK, Maven, the local Maven repository and the sources.

`.dockerignore` lets only `pom.xml` and `src/main` into the build, so the image has no dataset (`data/`), no
`.env`, no `target/`, no tests and no IDE files. Tests are not run in the image build: the database tests need
PostgreSQL (see [Tests](#tests)).

Why a `Dockerfile` and not Buildpacks (`mvn spring-boot:build-image`): the `Dockerfile` is short and shows every step
(base images, the user, the layers), it builds without Maven and Java on the machine, and it uses the same JDK image
as GitLab CI. Buildpacks give a good image without a file, but the result depends on the builder and is harder to
review.

### Configuration

All configuration is in environment variables; `docker-compose.yml` and `application.yaml` have no passwords,
secrets or hosts written in them.

- `.env` — the real values, in `.gitignore`. Docker Compose reads it by itself and substitutes `${...}` in
  `docker-compose.yml`; a missing key stops `docker compose up` with a message.
- `.env.example` — the committed template: every key, a placeholder value and a comment.

How the application finds the database:

| Where the application runs | Database address |
|---|---|
| on the developer's machine (`mvn spring-boot:run`) | `localhost:${DB_PORT}` — the port of the `postgres` container on the host (defaults in `application.yaml`) |
| in Docker Compose | `postgres:5432` — the name of the service in the network (`DB_HOST`, `DB_PORT` in `docker-compose.yml`) |

Keycloak has the same two addresses: `http://localhost:8180` from the host and `http://keycloak:8080` in the network.
The issuer (`iss`) of a token must match `issuer-uri` of the application, so Keycloak is started with
`KC_HOSTNAME=${KEYCLOAK_URL}`: every token has the issuer `http://localhost:8180/realms/bookrec`, also a token
requested inside the network. The application checks this issuer and reads the public keys through the network
(`KEYCLOAK_JWK_SET_URI=http://keycloak:8080/...`).

### Health checks

| Service | Check |
|---|---|
| `postgres` | `pg_isready` |
| `keycloak` | `GET /health/ready` on the management port 9000 |
| `app` | `GET /actuator/health` (public, includes the database) |

`depends_on: condition: service_healthy` starts a service only when the services it needs answer. A plain
`depends_on` waits only until the container has started: the application would try to connect to PostgreSQL that
does not accept connections yet, and fail.

## Running the application without Docker

For development the application runs on the machine and only PostgreSQL and Keycloak run in Docker. You need Java 25
and Maven, and `.env` as in [Quick start](#quick-start-docker).

```shell
docker compose up -d postgres keycloak
mvn spring-boot:run
```

The application reads `.env` itself (`spring.config.import` in `application.yaml`); environment variables with the
same names override it. It also starts `docker compose up postgres keycloak` by itself (`spring-boot-docker-compose`)
and leaves them running when it stops. At startup Flyway applies the migrations from
`src/main/resources/db/migration`. Hibernate only checks that the entities match the schema
(`spring.jpa.hibernate.ddl-auto: validate`) and never changes it.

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

**In Docker** (the stack is running, `docker compose up -d`):

```shell
mkdir -p rejected
docker compose --profile import run --rm import
```

The service `import` (profile `import`, so `docker compose up` does not start it) uses the same image as the
application. It is started with `--import --spring.main.web-application-type=none`: without a web server the
container stops when the import is finished, the API keeps working in the `app` container. `./data` is mounted
read-only to `/data`, `./rejected` to `/rejected`. The container runs as the non-root user `app` (uid 100): on Linux
create `rejected` before the run and let the container write into it (`chmod a+w rejected`). To show the messages
about single rows, add the argument: `docker compose --profile import run --rm import --import
--spring.main.web-application-type=none --app.import.show-log-info=true`.

**Without Docker for the application** (PostgreSQL is running, `.env` as in
[Quick start](#quick-start-docker)): build the jar and start it with the `--import` argument:

```shell
mvn -DskipTests package
java -jar target/book-rec-service-0.0.1-SNAPSHOT.jar --import
```

Start the jar, not `mvn spring-boot:run`: on the same data the import ran about 4 times slower with Maven. In IntelliJ
IDEA add `--import` to `Program arguments` of the run configuration.

- Without `--import` there is no import.
- The import starts after the web server has started, and the application keeps working after it. Press `Ctrl+C` to
  stop it. (The `import` container has no web server and stops by itself.)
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

Start the application (`docker compose up -d` or `mvn spring-boot:run`) and open the Swagger UI at
`http://localhost:8080/swagger-ui.html`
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
| `GET` and `HEAD /api/v1/**` (including search), Swagger UI, `/v3/api-docs`, `GET /actuator/health` | `200` | `200` |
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
docker compose up -d postgres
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
- `HealthEndpointTest` — the health check that Docker Compose calls answers `UP` without a token;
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
