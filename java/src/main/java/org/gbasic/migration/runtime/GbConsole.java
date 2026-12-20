package org.gbasic.migration.runtime;

import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class GbConsole {
    private final InputStream in;
    private final PrintStream out;

    public GbConsole(InputStream in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    public String trimmedInput(String prompt, GbOps.Site site) {
        byte[] line = GbInput.readLine(in, out, prompt)
                .orElseThrow(() -> site.error(1003, "trim expects a string"));
        return new String(GbInput.trim(line), StandardCharsets.UTF_8);
    }

    public GbNumber numberInput(String prompt, GbOps.Site site) {
        try {
            return GbInput.numberModifier(GbInput.readLine(in, out, prompt));
        } catch (NumberFormatException error) {
            throw site.error(1003, error.getMessage());
        }
    }

    public static void launch(Runnable program) {
        try {
            program.run();
        } catch (GbRuntimeException error) {
            System.err.println(error.diagnostic());
            System.exit(1);
        }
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
