package com.example.bookrecservice.importer.report;

import java.util.EnumMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * The counters of one imported file.
 */
public final class FileReport {

    private final String fileName;
    private final int    fileNumber;
    private final int    fileCount;

    private long rowsRead;
    private long rowsImported;

    private final Map<RejectReason, Long> rejectedByReason = new EnumMap<>(RejectReason.class);
    private final Map<String, Long>       corrections      = new TreeMap<>();

    /**
     * @param fileNumber the place of the file in the import, starting with 1
     * @param fileCount  the number of files in the import
     */
    public FileReport(String fileName, int fileNumber, int fileCount) {
        this.fileName   = fileName;
        this.fileNumber = fileNumber;
        this.fileCount  = fileCount;
    }

    public void rowRead() {
        rowsRead++;
    }

    public void rowImported() {
        rowsImported++;
    }

    public void rowRejected(RejectReason reason) {
        rejectedByReason.merge(reason, 1L, Long::sum);
    }

    /**
     * @param description what was corrected, for example {@code Age -> NULL}
     */
    public void valueCorrected(String description) {
        corrections.merge(description, 1L, Long::sum);
    }

    public String fileName() {
        return fileName;
    }

    public long rowsRead() {
        return rowsRead;
    }

    public long rowsImported() {
        return rowsImported;
    }

    public long rowsRejected() {
        return rejectedByReason.values().stream().mapToLong(Long::longValue).sum();
    }

    public long rowsRejected(RejectReason reason) {
        return rejectedByReason.getOrDefault(reason, 0L);
    }

    public int fileNumber() {
        return fileNumber;
    }

    public int fileCount() {
        return fileCount;
    }

    /** All corrected values of all columns. */
    public long correctedValues() {
        return corrections.values().stream().mapToLong(Long::longValue).sum();
    }

    public long correctedValues(String description) {
        return corrections.getOrDefault(description, 0L);
    }

    public String summary() {

        StringBuilder summary = new StringBuilder();

        summary.append("%s: read %d, imported %d, rejected %d".formatted(fileName, rowsRead, rowsImported, rowsRejected()));

        rejectedByReason.forEach((reason, count) -> summary.append("%n  rejected, %s: %d".formatted(reason.text(), count)));
        corrections.forEach((description, count) -> summary.append("%n  corrected, %s: %d".formatted(description, count)));

        return summary.toString();

    }

}
