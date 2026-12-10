package com.example.bookrecservice.importer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Starts the import when the application is started with the {@code --import} argument. It runs after the web server
 * has started. A failed import is written to the log, the application keeps working.
 */
@Component
class ImportRunner implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(ImportRunner.class);

    private final DatasetImporter importer;

    ImportRunner(DatasetImporter importer) {
        this.importer = importer;
    }

    @Override
    public void run(ApplicationArguments arguments) {

        if (!arguments.containsOption("import")) {
            return;
        }

        try {
            importer.importAll();
        } catch (Exception exception) {
            LOG.error("Import failed, the database was not changed", exception);
        }

    }

}
