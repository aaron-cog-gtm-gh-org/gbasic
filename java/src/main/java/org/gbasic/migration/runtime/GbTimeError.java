package org.gbasic.migration.runtime;

/** A catchable gBASIC runtime error raised by datetime/duration operations (code 1003). */
public final class GbTimeError extends RuntimeException {
    public static final int CODE = 1003;
    private final String domain;

    public GbTimeError(String message, String domain) {
        super(message);
        this.domain = domain;
    }

    public int code() {
        return CODE;
    }

    public String domain() {
        return domain;
    }

    /**
     * `on error goto next` around one statement: runs it and returns the message of the error it
     * raised, or "" (an unset error.message) when it completed.
     */
    public static String trap(Runnable statement) {
        try {
            statement.run();
            return "";
        } catch (GbTimeError error) {
            return error.getMessage();
        }
    }
}
