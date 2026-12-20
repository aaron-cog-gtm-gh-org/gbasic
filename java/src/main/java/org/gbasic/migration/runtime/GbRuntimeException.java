package org.gbasic.migration.runtime;

public final class GbRuntimeException extends IllegalArgumentException {
    private final int code;

    public GbRuntimeException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int code() {
        return code;
    }

    public static void requireArity(String function, int expected, int supplied) {
        if (supplied != expected) {
            throw new GbRuntimeException(1003, function + " expects " + expected
                    + (expected == 1 ? " argument, got " : " arguments, got ") + supplied);
        }
    }
}
