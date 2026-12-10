package com.example.bookrecservice.importer.clean;

/**
 * An author or a publisher name after cleaning.
 *
 * @param name the name with a capital first letter in every word and small other letters
 * @param key  the name in lower case, the same as {@code LOWER(name)} in the database
 */
public record NameValue(String name, String key) {
}
