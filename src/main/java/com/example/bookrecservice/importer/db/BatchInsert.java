package com.example.bookrecservice.importer.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Collection;

/**
 * Inserts rows with one prepared {@code INSERT}, sending them in batches. With {@code reWriteBatchedInserts=true} in
 * the JDBC URL the driver turns every batch into a few {@code INSERT ... VALUES (...), (...), ...} statements.
 */
public final class BatchInsert implements AutoCloseable {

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
    public static BatchInsert open(Connection connection, String insertSql) throws SQLException {
        return new BatchInsert(connection.prepareStatement(insertSql));
    }

    /**
     * Inserts one row for every value of the collection, for an {@code INSERT} with one column.
     */
    public static void insertAll(Connection connection, String insertSql, Collection<String> values) throws SQLException {

        try (BatchInsert insert = open(connection, insertSql)) {

            for (String value : values) {
                insert.row(value);
            }

            insert.finish();

        }

    }

    /**
     * @param values column values in the order of the {@code INSERT}, {@code null} is written as NULL
     */
    public void row(Object... values) throws SQLException {

        for (int index = 0; index < values.length; index++) {
            statement.setObject(index + 1, values[index]);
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
    public long finish() throws SQLException {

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
