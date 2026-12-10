package com.example.bookrecservice.importer;

import com.example.bookrecservice.config.ImportProperties;
import com.example.bookrecservice.importer.report.RowLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.stereotype.Component;

/**
 * Starts the import when the application is started with the {@code --import} argument. It runs after the web server
 * has started. A failed import is written to the log, the application keeps working.
 */
@Component
class ImportRunner implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(ImportRunner.class);

    private final DatasetImporter  importer;
    private final ImportProperties properties;
    private final LoggingSystem    loggingSystem;

    ImportRunner(DatasetImporter importer, ImportProperties properties, LoggingSystem loggingSystem) {
        this.importer      = importer;
        this.properties    = properties;
        this.loggingSystem = loggingSystem;
    }

    @Override
    public void run(ApplicationArguments arguments) {

        if (!arguments.containsOption("import")) {
            return;
        }

        loggingSystem.setLogLevel(RowLog.LOG.getName(), properties.showLogInfo() ? LogLevel.INFO : LogLevel.OFF);

        try {
            importer.importAll();
        } catch (Exception exception) {
            LOG.error("Import failed, the database was not changed", exception);
        }

    }

}
