package com.example.bookrecservice.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    // the name that @SecurityRequirement on the endpoints refers to
    public static final String BEARER_AUTH = "bearerAuth";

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

}
