package de.ardania.ardaontime.domain;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Checked exception raised when a persistence operation fails because the database
 * connection is unavailable, configuration is invalid, or an SQL statement fails.
 * <p>
 * Preserves a typed {@link ErrorType} so callers and command handlers can translate
 * persistence failures into accurate localized chat error keys via {@link #toErrorConfigKey()}.
 */
public class DatabaseException extends Exception {

    /**
     * Categorizes the underlying database failure so callers can distinguish outages from query errors.
     */
    public enum ErrorType {
        /** No SQL connection could be obtained from the pool or the database server is unreachable. */
        CONNECTION_UNAVAILABLE,
        /** Configured database or table identifiers are malformed or missing. */
        INVALID_CONFIGURATION,
        /** A prepared statement or DDL/DML query failed during execution. */
        QUERY_FAILED
    }

    /** Categorized failure type returned by {@link #getErrorType()}. */
    private final ErrorType errorType;

    /**
     * Creates a new {@link DatabaseException} with an error category and diagnostic message.
     *
     * @param errorType non-null error classification
     * @param message   descriptive diagnostic message
     * @throws NullPointerException if {@code errorType} is {@code null}
     */
    public DatabaseException(ErrorType errorType, String message) {
        super(message);
        this.errorType = Objects.requireNonNull(errorType, "errorType must not be null");
    }

    /**
     * Creates a new {@link DatabaseException} with an error category, diagnostic message, and root cause.
     *
     * @param errorType non-null error classification
     * @param message   descriptive diagnostic message
     * @param cause     underlying SQL or runtime exception, or {@code null}
     * @throws NullPointerException if {@code errorType} is {@code null}
     */
    public DatabaseException(ErrorType errorType, String message, @Nullable Throwable cause) {
        super(message, cause);
        this.errorType = Objects.requireNonNull(errorType, "errorType must not be null");
    }

    /**
     * Returns the categorized error type for this database failure.
     *
     * @return non-null {@link ErrorType}
     */
    public ErrorType getErrorType() {
        return errorType;
    }

    /**
     * Maps this database error category to the corresponding {@code config.yml} error message key.
     *
     * @return localized configuration key suitable for {@code MessageHandler.sendError}
     */
    public String toErrorConfigKey() {
        return switch (errorType) {
            case CONNECTION_UNAVAILABLE -> Constants.ERR_NO_CONNECTION_TO_SQL;
            case INVALID_CONFIGURATION, QUERY_FAILED -> Constants.ERR_EXECUTE;
        };
    }
}
