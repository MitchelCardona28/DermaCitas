package com.mycompany.dermacitas.config;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Executes units of work atomically over a single borrowed JDBC connection.
 *
 * <p>
 * Centralizes the {@code setAutoCommit(false)} / {@code commit} /
 * {@code rollback} lifecycle required by RNF-05 for appointment scheduling,
 * rescheduling, inventory movements and dermatologist deactivation (RN-16).
 * Every DAO must route its multi-statement writes through this class so that a
 * failure leaves the database untouched.
 * </p>
 */
public final class TransactionManager {
    private static final Logger LOGGER = Logger.getLogger(TransactionManager.class.getName());

    private TransactionManager() {
    }

    /**
     * Operation executed inside an open transaction.
     *
     * @param <T> type of the value produced by the work
     */
    @FunctionalInterface
    public interface TransactionalWork<T> {
        /**
         * Performs the work using the current transactional connection.
         *
         * @param connection connection with auto-commit disabled
         * @return the work result
         * @throws SQLException if a database operation fails
         */
        T run(Connection connection) throws SQLException;
    }

    /**
     * Runs {@code work} in its own atomic transaction and returns its result.
     *
     * <p>
     * The connection is committed when the work completes normally and
     * rolled back when it throws, whether the failure is a
     * {@link SQLException} or a validation {@link RuntimeException}
     * (for example a business-rule violation detected mid-transaction).
     * </p>
     *
     * @param description short label used for logging, e.g. {@code "agendar cita"}
     * @param work        the statements to execute atomically
     * @param <T>         result type
     * @return the value returned by {@code work}
     * @throws SQLException if obtaining, committing or rolling back the
     *                      transaction fails, or if {@code work} fails with one
     */
    public static <T> T inTransaction(String description,
            TransactionalWork<T> work)
            throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, description, exception);
                throw exception;
            } finally {
                restoreAutoCommit(connection);
            }
        }
    }

    /**
     * Executes {@code work} atomically when the operation produces no value.
     *
     * @param description short label used for logging
     * @param work        the statements to execute atomically
     * @throws SQLException if the transaction cannot be completed
     */
    public static void runAtomically(String description,
            TransactionalWork<Void> work)
            throws SQLException {
        inTransaction(description, work);
    }

    private static void rollback(Connection connection, String description,
            Exception originalException) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            originalException.addSuppressed(rollbackException);
            LOGGER.log(Level.SEVERE,
                    "No fue posible revertir la transacción: " + description,
                    rollbackException);
        }
    }

    private static void restoreAutoCommit(Connection connection) {
        try {
            connection.setAutoCommit(true);
        } catch (SQLException exception) {
            LOGGER.log(Level.WARNING,
                    "No fue posible restaurar auto-commit en la conexión",
                    exception);
        }
    }
}
