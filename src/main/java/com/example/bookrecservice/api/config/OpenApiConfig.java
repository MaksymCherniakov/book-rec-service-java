package com.example.bookrecservice.api.config;

import com.example.bookrecservice.api.dto.ProblemResponse;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.ResolvedSchema;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    public static final String BAD_REQUEST  = "#/components/responses/BadRequest";
    public static final String UNAUTHORIZED = "#/components/responses/Unauthorized";
    public static final String NOT_FOUND    = "#/components/responses/NotFound";
    public static final String CONFLICT     = "#/components/responses/Conflict";

    private static final String ANY_MEDIA_TYPE = "*/*";
    private static final String JSON           = "application/json";
    private static final String PROBLEM_JSON   = "application/problem+json";
    private static final String PROBLEM_SCHEMA = "#/components/schemas/ProblemResponse";

    @Bean
    public OpenAPI bookRecOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Book Recommendation Service")
                .description("Top books among a group of readers selected by age and location, "
                        + "and CRUD for books, authors and publishers")
                .version("v1"))
                .components(new Components().addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("JWT from Keycloak; needed to create, change and delete data")));
    }

    @Bean
    public GroupedOpenApi apiV1() {
        return GroupedOpenApi.builder()
                .group("api-v1")
                .pathsToMatch(ApiPaths.API_V1_ALL)
                .build();
    }

    // springdoc writes `*/*` for a response when the controller does not set `produces`; the API always answers JSON
    @Bean
    public OpenApiCustomizer jsonMediaTypeCustomizer() {
        return this::useJsonMediaType;
    }

    private void useJsonMediaType(OpenAPI openApi) {

        for (PathItem pathItem : openApi.getPaths().values()) {
            for (Operation operation : pathItem.readOperations()) {
                for (ApiResponse response : operation.getResponses().values()) {
                    Content content = response.getContent();
                    if (content != null && content.containsKey(ANY_MEDIA_TYPE)) {
                        content.addMediaType(JSON, content.remove(ANY_MEDIA_TYPE));
                    }
                }
            }
        }

    }

    // the error body is written by ApiExceptionHandler, no controller returns it, so springdoc does not see it
    @Bean
    public OpenApiCustomizer problemResponsesCustomizer() {
        return this::addProblemResponses;
    }

    private void addProblemResponses(OpenAPI openApi) {

        Components components = openApi.getComponents();

        ResolvedSchema problemSchema = ModelConverters.getInstance(true)
                .readAllAsResolvedSchema(new AnnotatedType().type(ProblemResponse.class));
        for (Map.Entry<String, Schema> schema : problemSchema.referencedSchemas.entrySet()) {
            components.addSchemas(schema.getKey(), schema.getValue());
        }

        components.addResponses("BadRequest", problemResponse(
                "A parameter, a path variable or the body is invalid: the value is wrong, the parameter is "
                        + "unknown or repeated, or the body is not valid JSON. `errors` lists every problem"));
        components.addResponses("Unauthorized", problemResponse(
                "No token or an invalid token. Also returned for a public GET that has an invalid token")
                .addHeaderObject("WWW-Authenticate", new Header()
                        .description("`Bearer`, with the reason when the token is invalid (RFC 6750)")
                        .schema(new StringSchema())));
        components.addResponses("NotFound", problemResponse(
                "The book, author or publisher does not exist"));
        components.addResponses("Conflict", problemResponse(
                "The request breaks uniqueness or a link: the ISBN or the name is taken, or the record "
                        + "that is deleted is still used"));

    }

    private static ApiResponse problemResponse(String description) {

        MediaType mediaType = new MediaType().schema(new Schema<>().$ref(PROBLEM_SCHEMA));

        return new ApiResponse()
                .description(description)
                .content(new Content().addMediaType(PROBLEM_JSON, mediaType));

    }

}
