package com.example.bookrecservice.importer;

import java.util.EnumMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * The counters of one imported file.
 */
final class FileReport {

    private final String fileName;

    private long rowsRead;
    private long rowsImported;

    private final Map<RejectReason, Long> rejectedByReason = new EnumMap<>(RejectReason.class);
    private final Map<String, Long>       corrections      = new TreeMap<>();

    FileReport(String fileName) {
        this.fileName = fileName;
    }

    void rowRead() {
        rowsRead++;
    }

    void rowImported() {
        rowsImported++;
    }

    void rowRejected(RejectReason reason) {
        rejectedByReason.merge(reason, 1L, Long::sum);
    }

    /**
     * @param description what was corrected, for example {@code Age -> NULL}
     */
    void valueCorrected(String description) {
        corrections.merge(description, 1L, Long::sum);
    }

    String fileName() {
        return fileName;
    }

    long rowsRead() {
        return rowsRead;
    }

    long rowsImported() {
        return rowsImported;
    }

    long rowsRejected() {
        return rejectedByReason.values().stream().mapToLong(Long::longValue).sum();
    }

    long rowsRejected(RejectReason reason) {
        return rejectedByReason.getOrDefault(reason, 0L);
    }

    long correctedValues(String description) {
        return corrections.getOrDefault(description, 0L);
    }

    String summary() {

        StringBuilder summary = new StringBuilder();

        summary.append("%s: read %d, imported %d, rejected %d".formatted(fileName, rowsRead, rowsImported, rowsRejected()));

        rejectedByReason.forEach((reason, count) -> summary.append("%n  rejected, %s: %d".formatted(reason.text(), count)));
        corrections.forEach((description, count) -> summary.append("%n  corrected, %s: %d".formatted(description, count)));

        return summary.toString();

    }

}
