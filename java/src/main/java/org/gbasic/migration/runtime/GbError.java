package org.gbasic.migration.runtime;

/** A gBASIC runtime error: the message the source raises, unchanged. */
public class GbError extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public GbError(String message) {
        super(message);
    }

    public GbError(String message, Throwable cause) {
        super(message, cause);
    }
}
