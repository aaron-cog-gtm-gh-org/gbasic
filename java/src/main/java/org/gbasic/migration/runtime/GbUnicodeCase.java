package org.gbasic.migration.runtime;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class GbUnicodeCase {
    private static final String TABLE_RESOURCE = "unicode-case.txt";
    private static final Tables TABLES = loadTables();

    private GbUnicodeCase() {}

    public static String upper(String text) {
        return map(text, TABLES.upper());
    }

    public static String lower(String text) {
        return map(text, TABLES.lower());
    }

    public static boolean caselessEquals(String left, String right) {
        return map(left, TABLES.fold()).equals(map(right, TABLES.fold()));
    }

    private static String map(String text, Map<Integer, String> mappings) {
        StringBuilder result = new StringBuilder(text.length());
        for (int i = 0; i < text.length();) {
            int codepoint = text.codePointAt(i);
            int next = i + Character.charCount(codepoint);
            // src/eval.c: Unicode Final_Sigma is contextual only for lower.
            if (mappings == TABLES.lower() && codepoint == 0x03a3 && finalSigma(text, i, next)) {
                result.appendCodePoint(0x03c2);
            } else {
                String mapped = mappings.get(codepoint);
                if (mapped == null) {
                    result.appendCodePoint(codepoint);
                } else {
                    result.append(mapped);
                }
            }
            i = next;
        }
        return result.toString();
    }

    private static boolean finalSigma(String text, int at, int next) {
        return adjacentCased(text, at, false) && !adjacentCased(text, next, true);
    }

    private static boolean adjacentCased(String text, int offset, boolean forward) {
        while (forward ? offset < text.length() : offset > 0) {
            int codepoint = forward ? text.codePointAt(offset) : text.codePointBefore(offset);
            if (!TABLES.ignorable().get(codepoint)) {
                return TABLES.cased().get(codepoint);
            }
            offset += forward ? Character.charCount(codepoint) : -Character.charCount(codepoint);
        }
        return false;
    }

    private static Tables loadTables() {
        var upper = new HashMap<Integer, String>();
        var lower = new HashMap<Integer, String>();
        var fold = new HashMap<Integer, String>();
        var cased = new BitSet();
        var ignorable = new BitSet();
        var resource = Objects.requireNonNull(GbUnicodeCase.class.getResourceAsStream(TABLE_RESOURCE), TABLE_RESOURCE);
        try (var reader = new BufferedReader(new InputStreamReader(resource, StandardCharsets.US_ASCII))) {
            String section = "";
            for (String line; (line = reader.readLine()) != null;) {
                if (line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("[")) {
                    section = line;
                    continue;
                }
                switch (section) {
                    case "[upper]" -> addMappings(upper, line);
                    case "[lower]" -> addMappings(lower, line);
                    case "[fold]" -> addMappings(fold, line);
                    case "[cased]" -> addRanges(cased, line);
                    case "[ignorable]" -> addRanges(ignorable, line);
                    default -> throw new IllegalStateException("Unexpected Unicode case table section: " + section);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read Unicode case tables", e);
        }
        return new Tables(Map.copyOf(upper), Map.copyOf(lower), Map.copyOf(fold), cased, ignorable);
    }

    private static void addMappings(Map<Integer, String> table, String line) {
        for (String entry : line.split(" ")) {
            String[] parts = entry.split(":");
            StringBuilder replacement = new StringBuilder();
            for (String codepoint : parts[1].split(",")) {
                replacement.appendCodePoint(hex(codepoint));
            }
            table.put(hex(parts[0]), replacement.toString());
        }
    }

    private static void addRanges(BitSet table, String line) {
        for (String entry : line.split(" ")) {
            int separator = entry.indexOf("..");
            table.set(hex(entry.substring(0, separator)), hex(entry.substring(separator + 2)) + 1);
        }
    }

    private static int hex(String text) {
        return Integer.parseInt(text, 16);
    }

    private record Tables(Map<Integer, String> upper, Map<Integer, String> lower, Map<Integer, String> fold,
                          BitSet cased, BitSet ignorable) {}
}
