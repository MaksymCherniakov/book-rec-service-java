package com.example.bookrecservice.importer;

import com.example.bookrecservice.importer.report.FileReport;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Imports one file of the dataset.
 */
interface FileImporter {

    /**
     * @param rejectedFile the file for the rows that did not pass the rules
     */
    FileReport importFile(Connection connection, Path inputFile, Path rejectedFile) throws IOException, SQLException;

}
