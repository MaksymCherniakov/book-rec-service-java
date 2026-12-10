package com.example.bookrecservice.importer.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Runs SQL statements one after another, sent to the database in one batch.
 */
public final class SqlStatements {

    private SqlStatements() {
    }

    @SuppressWarnings("SqlSourceToSinkFlow") // the importers pass only their own constant statements
    public static void execute(Connection connection, String... sql) throws SQLException {

        try (Statement statement = connection.createStatement()) {

            for (String text : sql) {
                statement.addBatch(text);
            }

            statement.executeBatch();

        }

    }

}
