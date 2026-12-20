package org.gbasic.migration.runtime;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class GbConsole {
    private final InputStream in;
    private final PrintStream out;

    public GbConsole(InputStream in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    public String input(String prompt) {
        byte[] label = prompt.getBytes(StandardCharsets.UTF_8);
        out.write(label, 0, label.length);
        out.flush();
        var bytes = new ByteArrayOutputStream();
        try {
            int next;
            while ((next = in.read()) != -1 && next != '\n') {
                bytes.write(next);
            }
            if (next == -1 && bytes.size() == 0) {
                throw new IllegalArgumentException("trim expects a string");
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        byte[] line = bytes.toByteArray();
        int length = line.length;
        if (length > 0 && line[length - 1] == '\r') {
            length--;
        }
        return new String(line, 0, length, StandardCharsets.UTF_8);
    }

    public static String trim(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && isSpace(value.charAt(start))) {
            start++;
        }
        while (end > start && isSpace(value.charAt(end - 1))) {
            end--;
        }
        return value.substring(start, end);
    }

    public static String lower(String value) {
        return value.toLowerCase(Locale.ROOT);
    }

    private static boolean isSpace(char c) {
        return c == ' ' || (c >= '\t' && c <= '\r');
    }

    public void print(String value) {
        GbPrint.print(out, value);
    }
}
