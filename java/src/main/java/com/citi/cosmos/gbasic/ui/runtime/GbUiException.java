package com.citi.cosmos.gbasic.ui.runtime;

/**
 * Runtime exception raised by gBASIC UI verbs (e.g., ui.at on a non-grid widget).
 */
public final class GbUiException extends RuntimeException {
    public GbUiException(String message) {
        super(message);
    }
}
