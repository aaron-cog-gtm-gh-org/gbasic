package org.gbasic.migration.runtime;

/**
 * A located gBASIC runtime error: the fields a program reads as {@code error.message},
 * {@code error.code}, {@code error.source}, {@code error.line} and {@code error.column}.
 * Line and column are positions in the original gBASIC source.
 */
public final class GbError extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final long code;
    private final String source;
    private final long line;
    private final long column;

    public GbError(String message) {
        this(message, null);
    }

    public GbError(String message, Throwable cause) {
        super(message, cause);
        this.code = 0;
        this.source = "";
        this.line = 0;
        this.column = 0;
    }

    public GbError(String message, long code, String source, long line, long column) {
        super(message, null, false, false);
        this.code = code;
        this.source = source;
        this.line = line;
        this.column = column;
    }

    public long code() {
        return code;
    }

    public String source() {
        return source;
    }

    public long line() {
        return line;
    }

    public long column() {
        return column;
    }
}
