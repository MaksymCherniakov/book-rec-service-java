package com.example.bookrecservice.importer;

import java.util.Set;

/**
 * @param tags        unique tags of the location, may be empty
 * @param partDropped {@code true} if a part of the location was dropped because it is not a valid tag
 */
record LocationTags(Set<String> tags, boolean partDropped) {
}
