package com.example.bookrecservice.importer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Writes a line to the log each time another 5% of a file is read.
 */
final class ProgressLog {

    private static final Logger LOG = LoggerFactory.getLogger(ProgressLog.class);

    private static final int STEP_PERCENT = 5;

    private final FileReport report;

    private final long startNanos = System.nanoTime();

    private int nextPercent = STEP_PERCENT;

    ProgressLog(FileReport report) {
        this.report = report;
    }

    void update(int percentRead) {

        if (percentRead < nextPercent) {
            return;
        }

        long seconds = (System.nanoTime() - startNanos) / 1_000_000_000;

        LOG.info("{}: {}% read, rows read {}, imported {}, rejected {}, {} s", report.fileName(), percentRead,
                report.rowsRead(), report.rowsImported(), report.rowsRejected(), seconds);

        nextPercent = percentRead / STEP_PERCENT * STEP_PERCENT + STEP_PERCENT;

    }

}
