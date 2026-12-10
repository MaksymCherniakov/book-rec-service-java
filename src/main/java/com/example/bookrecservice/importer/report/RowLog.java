package com.example.bookrecservice.importer.report;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The messages about single rows: {@code ERROR} for a rejected row, {@code INFO} for a corrected value. They are off by
 * default, because there can be hundreds of thousands of them. Start the application with
 * {@code --logging.level.import-rows=INFO} to show them in the console.
 */
public final class RowLog {

    public static final Logger LOG = LoggerFactory.getLogger("import-rows");

    private RowLog() {
    }

}
