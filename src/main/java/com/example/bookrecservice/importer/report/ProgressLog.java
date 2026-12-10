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

    private int nextPercent = STEP_PERCENT;

    public ProgressLog(FileReport report) {
        this.report = report;
    }

    public void update(int percentRead) {

        if (percentRead < nextPercent) {
            return;
        }

        write(percentRead);

        nextPercent = percentRead / STEP_PERCENT * STEP_PERCENT + STEP_PERCENT;

    }

    public void finish() {
        write(100);
    }

    private void write(int percentRead) {

        if (LOG.isInfoEnabled()) {
            LOG.info("{} (file {} of {}): {}% read, rows processed {} of {}", report.fileName(), report.fileNumber(),
                    report.fileCount(), percentRead, report.rowsRead(), report.rowsTotal());
        }

    }

}
