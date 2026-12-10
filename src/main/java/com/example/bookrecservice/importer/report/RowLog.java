package com.example.bookrecservice.importer.report;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The messages about single rows: {@code ERROR} for a rejected row, {@code INFO} for a corrected value. They are off by
 * default, because there can be hundreds of thousands of them. {@code ImportRunner} turns them on when
 * {@code app.import.show-log-info} is {@code true}, for example with the argument
 * {@code --app.import.show-log-info=true}.
 */
public final class RowLog {

    public static final Logger LOG = LoggerFactory.getLogger("import-rows");

    private RowLog() {
    }

}
