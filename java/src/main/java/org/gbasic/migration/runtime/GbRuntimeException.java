package org.gbasic.migration.runtime;

import java.util.ArrayList;
import java.util.List;

public final class GbRuntimeException extends IllegalArgumentException {
    public record Frame(String name, String library, String source, int line, int column) {}

    private final int code;
    private final String source;
    private final int line;
    private final int column;
    private final List<Frame> frames = new ArrayList<>();
    private Frame callerFrame;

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

    public GbRuntimeException addFrame(Frame frame) {
        frames.add(frame);
        return this;
    }

    public GbRuntimeException addCallerFrame(Frame frame) {
        callerFrame = frame;
        return this;
    }

    public String diagnostic() {
        var diagnostic = new StringBuilder("runtime error at ").append(source).append(':')
                .append(line).append(':').append(column).append(": ").append(getMessage());
        int headerLength = diagnostic.length();
        String lastLibrary = null;
        for (var frame : frames) {
            if (frame.library() == null) {
                appendCall(diagnostic, frame);
                lastLibrary = null;
            } else {
                if (!frame.source().equals(source) && !frame.library().equals(lastLibrary))
                    diagnostic.append("\n  in library ").append(frame.library());
                lastLibrary = frame.library();
            }
        }
        if (callerFrame != null && diagnostic.length() > headerLength) appendCall(diagnostic, callerFrame);
        return diagnostic.toString();
    }

    private static void appendCall(StringBuilder diagnostic, Frame frame) {
        diagnostic.append("\n  in ").append(frame.name()).append("  ").append(frame.source())
                .append(':').append(frame.line()).append(':').append(frame.column());
    }

    public static void requireArity(String function, int expected, int supplied) {
        if (supplied != expected) {
            throw new GbRuntimeException(1003, function + " expects " + expected
                    + (expected == 1 ? " argument, got " : " arguments, got ") + supplied);
        }
    }
}
