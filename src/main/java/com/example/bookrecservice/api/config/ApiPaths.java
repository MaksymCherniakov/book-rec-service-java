package com.example.bookrecservice.api.config;

/**
 * Paths of the API in one place. A new version of the API is a new prefix (/api/v2); the old one stays for the
 * clients that use it.
 */
public final class ApiPaths {

    public static final String API_V1 = "/api/v1";

    // every path of version 1: the Swagger group and the check of the query parameters use it
    public static final String API_V1_ALL = API_V1 + "/**";

    public static final String BOOKS      = API_V1 + "/books";
    public static final String AUTHORS    = API_V1 + "/authors";
    public static final String PUBLISHERS = API_V1 + "/publishers";

    private ApiPaths() {
    }

}
