package com.example.bookrecservice.importer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Inserts rows with one prepared {@code INSERT}, sending them in batches. With {@code reWriteBatchedInserts=true} in
 * the JDBC URL the driver turns every batch into a few {@code INSERT ... VALUES (...), (...), ...} statements.
 */
final class BatchInsert implements AutoCloseable {

    private static final int BATCH_SIZE = 5000;

    private final PreparedStatement statement;

    private int  rowsInBatch;
    private long rows;

    private BatchInsert(PreparedStatement statement) {
        this.statement = statement;
    }

    /**
     * @param insertSql {@code INSERT ... VALUES (?, ?, ...)} with one {@code ?} for every column
     */
    static BatchInsert open(Connection connection, String insertSql) throws SQLException {
        return new BatchInsert(connection.prepareStatement(insertSql));
    }

    /**
     * @param values column values in the order of the {@code INSERT}, {@code null} is written as NULL
     */
    void row(String... values) throws SQLException {

        for (int index = 0; index < values.length; index++) {
            statement.setString(index + 1, values[index]);
        }

        statement.addBatch();

        rowsInBatch++;
        rows++;

        if (rowsInBatch >= BATCH_SIZE) {
            send();
        }

    }

    /**
     * @return the number of rows that were added
     */
    long finish() throws SQLException {

        send();

        return rows;

    }

    @Override
    public void close() throws SQLException {
        statement.close();
    }

    private void send() throws SQLException {

        if (rowsInBatch > 0) {
            statement.executeBatch();
            rowsInBatch = 0;
        }

    }

}
