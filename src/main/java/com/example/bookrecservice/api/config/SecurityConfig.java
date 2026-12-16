package com.example.bookrecservice.api.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * The service is an OAuth2 resource server: Keycloak issues the tokens, the service only checks the signature and the
 * issuer of the JWT (the keys come from the jwk-set-uri). Without a web server (the import container) there is
 * nothing to protect, so the configuration is not loaded.
 */
@Configuration
@ConditionalOnWebApplication
public class SecurityConfig {

    private static final String[] PUBLIC_PATHS = {
            "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**", "/error", "/actuator/health"
    };

    @Bean
    public SecurityFilterChain apiSecurityFilterChain(HttpSecurity http,
                                                      AuthenticationEntryPoint unauthorizedEntryPoint,
                                                      AccessDeniedHandler forbiddenHandler) throws Exception {
        return http
                // a bearer token is sent by the client code, not by the browser on its own, and there are no
                // cookies or sessions, so there is nothing for a CSRF attack to use
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        // the container forwards a failed request to /error with the original method, so without
                        // this rule the error page of a POST or DELETE would be answered with 401 or 403
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, ApiPaths.API_V1_ALL).permitAll()
                        .requestMatchers(HttpMethod.HEAD, ApiPaths.API_V1_ALL).permitAll()
                        .requestMatchers(HttpMethod.POST, ApiPaths.API_V1_ALL).authenticated()
                        .requestMatchers(HttpMethod.PUT, ApiPaths.API_V1_ALL).authenticated()
                        .requestMatchers(HttpMethod.PATCH, ApiPaths.API_V1_ALL).authenticated()
                        .requestMatchers(HttpMethod.DELETE, ApiPaths.API_V1_ALL).authenticated()
                        .requestMatchers(HttpMethod.GET, PUBLIC_PATHS).permitAll()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(unauthorizedEntryPoint)
                        .accessDeniedHandler(forbiddenHandler))
                .build();
    }

    // 401: no token or a bad token. The standard class sets the status and the WWW-Authenticate header (RFC 6750),
    // ApiExceptionHandler writes the body, so the error looks like every other error of the API
    @Bean
    public AuthenticationEntryPoint unauthorizedEntryPoint(
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {

        BearerTokenAuthenticationEntryPoint bearerEntryPoint = new BearerTokenAuthenticationEntryPoint();

        return (request, response, exception) -> {
            bearerEntryPoint.commence(request, response, exception);
            exceptionResolver.resolveException(request, response, null, exception);
        };

    }

    // 403: the token is valid but does not give the access
    @Bean
    public AccessDeniedHandler forbiddenHandler(
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {

        BearerTokenAccessDeniedHandler bearerHandler = new BearerTokenAccessDeniedHandler();

        return (request, response, exception) -> {
            bearerHandler.handle(request, response, exception);
            exceptionResolver.resolveException(request, response, null, exception);
        };

    }

}
