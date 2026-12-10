package com.example.bookrecservice.importer.report;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * The counters of one imported file.
 */
public final class FileReport {

    private final String fileName;
    private final int    fileNumber;
    private final int    fileCount;
    private final long   rowsTotal;
    private final Instant startedAt = Instant.now();

    private Instant finishedAt;

    private long rowsRead;
    private long rowsImported;

    private final Map<RejectReason, Long> rejectedByReason = new EnumMap<>(RejectReason.class);
    private final Map<String, Long>       corrections      = new TreeMap<>();

    /**
     * @param fileNumber the place of the file in the import, starting with 1
     * @param fileCount  the number of files in the import
     * @param rowsTotal  the number of rows in the file
     */
    public FileReport(String fileName, int fileNumber, int fileCount, long rowsTotal) {
        this.fileName   = fileName;
        this.fileNumber = fileNumber;
        this.fileCount  = fileCount;
        this.rowsTotal  = rowsTotal;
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

    /** Marks the end of the file, the duration does not grow after it. */
    public void finish() {
        finishedAt = Instant.now();
    }

    /** The time from the creation of the report to {@link #finish()}, or to now if the file is not finished. */
    public Duration duration() {
        return Duration.between(startedAt, finishedAt == null ? Instant.now() : finishedAt);
    }

    public int fileNumber() {
        return fileNumber;
    }

    public int fileCount() {
        return fileCount;
    }

    public long rowsTotal() {
        return rowsTotal;
    }

    public long correctedValues(String description) {
        return corrections.getOrDefault(description, 0L);
    }

    /** All corrected values of all columns. */
    public long correctedValues() {
        return corrections.values().stream().mapToLong(Long::longValue).sum();
    }

    /** The report of the file as JSON, every item on its own line. */
    public String summary() {

        Map<String, Long> rejectedByReasonText = new LinkedHashMap<>();
        rejectedByReason.forEach((reason, count) -> rejectedByReasonText.put(reason.text(), count));

        Map<String, Object> errors = new LinkedHashMap<>();
        errors.put("total", rowsRejected());
        errors.put("byReason", rejectedByReasonText);

        Map<String, Object> infos = new LinkedHashMap<>();
        infos.put("total", correctedValues());
        infos.put("byColumn", corrections);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("file", fileName);
        summary.put("duration", Json.duration(duration()));
        summary.put("read", rowsRead);
        summary.put("imported", rowsImported);
        summary.put("errors", errors);
        summary.put("infos", infos);

        return Json.pretty(summary);

    }

}
