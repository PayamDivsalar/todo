package com.payamdivsalar.todo.service.repository;

/**
 * Signals a failure while accessing or persisting application data.
 *
 * <p>This exception is deliberately separate from empty search results: a
 * repository returns {@link java.util.Optional#empty()} or an empty list when
 * nothing matches, and throws this exception only when the storage itself fails.
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
