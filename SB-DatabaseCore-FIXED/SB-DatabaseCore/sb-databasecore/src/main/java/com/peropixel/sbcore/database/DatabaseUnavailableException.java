package com.peropixel.sbcore.database;

/**
 * Thrown internally by {@link QueryExecutor} when a database operation
 * fails after exhausting all configured retry attempts
 * ({@code retry.max-attempts} in {@code config.yml}).
 *
 * <p>This is always caught within {@code QueryExecutor} itself and never
 * propagates to API callers - it triggers fail-safe handling (writing to
 * local disk storage, falling back to cached/default data, etc.) instead.</p>
 */
public class DatabaseUnavailableException extends RuntimeException {

    public DatabaseUnavailableException(String operation, Throwable cause) {
        super("Operation '" + operation + "' failed after all retry attempts", cause);
    }
}
