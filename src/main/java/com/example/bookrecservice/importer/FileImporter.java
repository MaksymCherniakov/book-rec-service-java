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

    FileReport importFile(Connection connection, Path inputFile, Path rejectedFile, int fileNumber)
            throws IOException, SQLException;

}
