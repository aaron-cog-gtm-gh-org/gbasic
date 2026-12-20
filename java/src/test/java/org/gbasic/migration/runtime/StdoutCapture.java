package org.gbasic.migration.runtime;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/** Captures stdout around code that may raise, so a test can read what was printed before the raise. */
public final class StdoutCapture {
    public record Result(String stdout, RuntimeException raised) {}

    private StdoutCapture() {}

    public static synchronized Result run(Runnable body) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        RuntimeException raised = null;
        try (PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            body.run();
        } catch (RuntimeException e) {
            raised = e;
        } finally {
            System.setOut(previous);
        }
        return new Result(bytes.toString(StandardCharsets.UTF_8), raised);
    }
}
