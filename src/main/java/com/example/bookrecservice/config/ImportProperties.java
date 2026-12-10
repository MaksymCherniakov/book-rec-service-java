package com.example.bookrecservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

/**
 * @param inputDir     folder with books.csv, users.csv, ratings.csv
 * @param rejectedDir  folder for rejected-books.csv, rejected-users.csv, rejected-ratings.csv
 * @param showLogInfo  {@code true} to write the messages about single rows (rejected, corrected) to the log
 */
@ConfigurationProperties("app.import")
public record ImportProperties(Path inputDir, Path rejectedDir, boolean showLogInfo) {
}
