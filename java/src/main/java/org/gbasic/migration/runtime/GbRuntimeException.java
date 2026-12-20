package org.gbasic.migration.runtime;

public final class GbRuntimeException extends IllegalArgumentException {
    private final int code;
    private final String source;
    private final int line;
    private final int column;

    public GbRuntimeException(int code, String message) {
        super(message);
        this.code = code;
        this.source = "";
        this.line = 0;
        this.column = 0;
    }

    public GbRuntimeException(int code, String message, String source, int line, int column) {
        super(message);
        this.code = code;
        this.source = source;
        this.line = line;
        this.column = column;
        setStackTrace(new StackTraceElement[0]);
    }

    public int code() {
        return code;
    }

    public String source() { return source; }
    public int line() { return line; }
    public int column() { return column; }

    public static void requireArity(String function, int expected, int supplied) {
        if (supplied != expected) {
            throw new GbRuntimeException(1003, function + " expects " + expected
                    + (expected == 1 ? " argument, got " : " arguments, got ") + supplied);
        }
    }
}
