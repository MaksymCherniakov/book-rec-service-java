package com.example.bookrecservice.importer.report;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Writes a line to the log each time another 5% of a file is read.
 */
public final class ProgressLog {

    private static final Logger LOG = LoggerFactory.getLogger(ProgressLog.class);

    private static final int STEP_PERCENT = 5;

    private final FileReport report;

    private final long startNanos = System.nanoTime();

    private int nextPercent = STEP_PERCENT;

    public ProgressLog(FileReport report) {
        this.report = report;
    }

    public void update(int percentRead) {

        if (percentRead < nextPercent) {
            return;
        }

        if (LOG.isInfoEnabled()) {
            LOG.info("{} (file {} of {}): {}% read, rows read {}, imported {}, rejected (ERROR) {}, corrected (INFO) {}, "
                    + "elapsed {}", report.fileName(), report.fileNumber(), report.fileCount(), percentRead,
                    report.rowsRead(), report.rowsImported(), report.rowsRejected(), report.correctedValues(),
                    elapsed());
        }

        nextPercent = percentRead / STEP_PERCENT * STEP_PERCENT + STEP_PERCENT;

    }

    /** Time since the start of the file as minutes:seconds. */
    private String elapsed() {

        long seconds = (System.nanoTime() - startNanos) / 1_000_000_000;

        return "%d:%02d".formatted(seconds / 60, seconds % 60);

    }

}
