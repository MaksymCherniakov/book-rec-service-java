package com.example.bookrecservice.api.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// the real OpenAPI document that springdoc builds from the controllers; needs PostgreSQL from Docker Compose, like
// the other database tests. No token is sent anywhere in this class: the document is public
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentTest {

    private static final String API_DOCS_URL   = "/v3/api-docs";
    private static final String SWAGGER_UI_URL = "/swagger-ui/index.html";

    private static final String BOOKS_PATH           = "/api/v1/books";
    private static final String BOOK_PATH            = BOOKS_PATH + "/{isbn}";
    private static final String SEARCH_PATH          = BOOKS_PATH + "/search";
    private static final String AUTHORS_PATH         = "/api/v1/authors";
    private static final String AUTHOR_PATH          = AUTHORS_PATH + "/{id}";
    private static final String AUTHOR_BOOKS_PATH    = AUTHOR_PATH + "/books";
    private static final String PUBLISHERS_PATH      = "/api/v1/publishers";
    private static final String PUBLISHER_PATH       = PUBLISHERS_PATH + "/{id}";
    private static final String PUBLISHER_BOOKS_PATH = PUBLISHER_PATH + "/books";

    private static final String BEARER_SCHEME = "bearerAuth";

    // the methods that need a token (SPEC 4.1); GET is public
    private static final Set<String> WRITE_METHODS = Set.of("post", "put", "patch", "delete");

    // the statuses of every operation, written by hand from SPEC 4.6 (API-001, API-002) and 4.4: 400 and 401 are
    // possible everywhere, 404 when the path has an ISBN or an id, 409 when the request can break uniqueness or a link
    private static final Map<String, Set<String>> EXPECTED_STATUSES = Map.ofEntries(
            Map.entry(operation("get", SEARCH_PATH), Set.of("200", "400", "401")),
            Map.entry(operation("get", BOOKS_PATH), Set.of("200", "400", "401")),
            Map.entry(operation("post", BOOKS_PATH), Set.of("201", "400", "401", "409")),
            Map.entry(operation("get", BOOK_PATH), Set.of("200", "400", "401", "404")),
            Map.entry(operation("put", BOOK_PATH), Set.of("200", "400", "401", "404")),
            Map.entry(operation("delete", BOOK_PATH), Set.of("204", "400", "401", "404", "409")),
            Map.entry(operation("get", AUTHORS_PATH), Set.of("200", "400", "401")),
            Map.entry(operation("post", AUTHORS_PATH), Set.of("201", "400", "401", "409")),
            Map.entry(operation("get", AUTHOR_PATH), Set.of("200", "400", "401", "404")),
            Map.entry(operation("put", AUTHOR_PATH), Set.of("200", "400", "401", "404", "409")),
            Map.entry(operation("delete", AUTHOR_PATH), Set.of("204", "400", "401", "404", "409")),
            Map.entry(operation("get", AUTHOR_BOOKS_PATH), Set.of("200", "400", "401", "404")),
            Map.entry(operation("get", PUBLISHERS_PATH), Set.of("200", "400", "401")),
            Map.entry(operation("post", PUBLISHERS_PATH), Set.of("201", "400", "401", "409")),
            Map.entry(operation("get", PUBLISHER_PATH), Set.of("200", "400", "401", "404")),
            Map.entry(operation("put", PUBLISHER_PATH), Set.of("200", "400", "401", "404", "409")),
            Map.entry(operation("delete", PUBLISHER_PATH), Set.of("204", "400", "401", "404", "409")),
            Map.entry(operation("get", PUBLISHER_BOOKS_PATH), Set.of("200", "400", "401", "404")));

    // the creating endpoints, they answer 201 with the header Location
    private static final List<String> CREATING_PATHS = List.of(BOOKS_PATH, AUTHORS_PATH, PUBLISHERS_PATH);

    // the error responses that the endpoints refer to
    private static final List<String> ERROR_RESPONSES = List.of("BadRequest", "Unauthorized", "NotFound", "Conflict");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    // the document, read from the running application
    private JsonNode document;

    @BeforeEach
    void readDocument() throws Exception {

        String body = mockMvc.perform(get(API_DOCS_URL))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        document = jsonMapper.readTree(body);

    }

    @Test
    void apiDocs_shouldReturnJson_whenNoTokenIsSent() throws Exception {

        mockMvc.perform(get(API_DOCS_URL))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));

        assertThat(document.path("openapi").asString()).startsWith("3.");

    }

    @Test
    void swaggerUi_shouldReturnOk_whenNoTokenIsSent() throws Exception {

        mockMvc.perform(get(SWAGGER_UI_URL))
                .andExpect(status().isOk());

    }

    @Test
    void apiDocs_shouldDeclareBearerScheme_whenDocumentIsRead() {

        JsonNode scheme = document.path("components").path("securitySchemes").path(BEARER_SCHEME);

        assertThat(scheme.path("type").asString()).isEqualTo("http");
        assertThat(scheme.path("scheme").asString()).isEqualTo("bearer");
        assertThat(scheme.path("bearerFormat").asString()).isEqualTo("JWT");

    }

    @Test
    void apiDocs_shouldRequireBearer_whenOperationChangesData() {

        List<String> withoutBearer = new ArrayList<>();
        int checked = 0;

        for (Map.Entry<String, JsonNode> path : document.path("paths").properties()) {
            for (Map.Entry<String, JsonNode> method : path.getValue().properties()) {
                if (!WRITE_METHODS.contains(method.getKey())) {
                    continue;
                }
                checked++;
                if (!method.getValue().path("security").path(0).has(BEARER_SCHEME)) {
                    withoutBearer.add(operation(method.getKey(), path.getKey()));
                }
            }
        }

        assertThat(checked).isPositive();
        assertThat(withoutBearer).isEmpty();

    }

    @Test
    void apiDocs_shouldNotRequireBearer_whenOperationReadsData() {

        List<String> withBearer = new ArrayList<>();
        int checked = 0;

        for (Map.Entry<String, JsonNode> path : document.path("paths").properties()) {
            JsonNode read = path.getValue().path("get");
            if (read.isMissingNode()) {
                continue;
            }
            checked++;
            if (read.has("security")) {
                withBearer.add(operation("get", path.getKey()));
            }
        }

        assertThat(checked).isPositive();
        assertThat(withBearer).isEmpty();

    }

    @Test
    void apiDocs_shouldDescribeOnlyRealStatuses_whenEveryOperationIsRead() {

        Map<String, Set<String>> actualStatuses = new HashMap<>();

        for (Map.Entry<String, JsonNode> path : document.path("paths").properties()) {
            for (Map.Entry<String, JsonNode> method : path.getValue().properties()) {
                actualStatuses.put(operation(method.getKey(), path.getKey()),
                        Set.copyOf(method.getValue().path("responses").propertyNames()));
            }
        }

        assertThat(actualStatuses).isEqualTo(EXPECTED_STATUSES);

    }

    @Test
    void apiDocs_shouldDescribeProblemBody_whenErrorResponsesAreRead() {

        for (String name : ERROR_RESPONSES) {
            JsonNode problemJson = document.path("components").path("responses").path(name)
                    .path("content").path(MediaType.APPLICATION_PROBLEM_JSON_VALUE);

            assertThat(problemJson.path("schema").path("$ref").asString())
                    .as("schema of the response %s", name)
                    .endsWith("/ProblemResponse");
        }

        JsonNode schemas = document.path("components").path("schemas");

        assertThat(schemas.path("ProblemResponse").path("properties").propertyNames())
                .containsExactlyInAnyOrder("title", "status", "detail", "instance", "errors");
        assertThat(schemas.path("ParameterError").path("properties").propertyNames())
                .containsExactlyInAnyOrder("parameter", "message");

    }

    @Test
    void apiDocs_shouldDescribeLocationHeader_whenResourceIsCreated() {

        for (String path : CREATING_PATHS) {
            JsonNode created = document.path("paths").path(path).path("post").path("responses").path("201");

            assertThat(created.path("headers").has("Location"))
                    .as("header Location of POST %s", path)
                    .isTrue();
        }

    }

    @Test
    void apiDocs_shouldUseJsonMediaType_whenResponseHasBody() {

        List<String> notJson = new ArrayList<>();

        for (Map.Entry<String, JsonNode> path : document.path("paths").properties()) {
            for (Map.Entry<String, JsonNode> method : path.getValue().properties()) {
                for (JsonNode response : method.getValue().path("responses").values()) {
                    for (String mediaType : response.path("content").propertyNames()) {
                        if (!MediaType.APPLICATION_JSON_VALUE.equals(mediaType)) {
                            notJson.add(operation(method.getKey(), path.getKey()) + " " + mediaType);
                        }
                    }
                }
            }
        }

        assertThat(notJson).isEmpty();

    }

    private static String operation(String method, String path) {
        return method + " " + path;
    }

}
