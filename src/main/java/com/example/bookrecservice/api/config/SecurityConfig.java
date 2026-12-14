package com.example.bookrecservice.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * The service is an OAuth2 resource server: Keycloak issues the tokens, the service only checks the signature and the
 * issuer of the JWT (the keys come from the jwk-set-uri).
 */
@Configuration
public class SecurityConfig {

    private static final String[] PUBLIC_PATHS = {
            "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**", "/error"
    };

    @Bean
    public SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                // a bearer token is sent by the client code, not by the browser on its own, and there are no
                // cookies or sessions, so there is nothing for a CSRF attack to use
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET, ApiPaths.API_V1_ALL).permitAll()
                        .requestMatchers(HttpMethod.POST, ApiPaths.API_V1_ALL).authenticated()
                        .requestMatchers(HttpMethod.PUT, ApiPaths.API_V1_ALL).authenticated()
                        .requestMatchers(HttpMethod.PATCH, ApiPaths.API_V1_ALL).authenticated()
                        .requestMatchers(HttpMethod.DELETE, ApiPaths.API_V1_ALL).authenticated()
                        .requestMatchers(HttpMethod.GET, PUBLIC_PATHS).permitAll()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .build();
    }

}
