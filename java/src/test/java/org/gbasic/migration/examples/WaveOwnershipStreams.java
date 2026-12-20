package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.function.BiFunction;

/** Captures stdout, stderr and the exit status of a wave-1-13 port's run(out, err). */
record WaveOwnershipStreams(String out, String err, int status) {
    static WaveOwnershipStreams capture(BiFunction<PrintStream, PrintStream, Integer> run) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int status;
        try (PrintStream o = new PrintStream(out, true, StandardCharsets.UTF_8);
                PrintStream e = new PrintStream(err, true, StandardCharsets.UTF_8)) {
            status = run.apply(o, e);
        }
        return new WaveOwnershipStreams(out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8),
                status);
    }
}
