package com.example.bookrecservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

/**
 * @param inputDir    folder with books.csv, users.csv, ratings.csv
 * @param rejectedDir folder for rejected-books.csv, rejected-users.csv, rejected-ratings.csv
 */
@ConfigurationProperties("app.import")
public record ImportProperties(Path inputDir, Path rejectedDir) {
}
