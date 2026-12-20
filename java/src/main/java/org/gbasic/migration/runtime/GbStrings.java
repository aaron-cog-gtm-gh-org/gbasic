package org.gbasic.migration.runtime;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class GbStrings {
    private GbStrings() {}

    private static final class Uppercase {
        private static final Map<Integer, String> MAPPINGS = loadMappings();
    }

    public static String upper(Object value) {
        if (!(value instanceof String text)) {
            throw new GbRuntimeException(1003, "upper expects a string");
        }
        StringBuilder result = new StringBuilder(text.length());
        text.codePoints().forEach(cp -> {
            String replacement = Uppercase.MAPPINGS.get(cp);
            if (replacement == null) {
                result.appendCodePoint(cp);
            } else {
                result.append(replacement);
            }
        });
        return result.toString();
    }

    public static byte[] upperUtf8(byte[] text) {
        ByteArrayOutputStream result = new ByteArrayOutputStream(text.length);
        for (int i = 0; i < text.length;) {
            int first = Byte.toUnsignedInt(text[i]);
            int width = utf8Width(first);
            int cp = decode(text, i, first, width);
            if (cp < 0) {
                // src/eval.c:2698-2706: malformed UTF-8 is carried byte for byte.
                result.write(first);
                i++;
                continue;
            }
            String replacement = Uppercase.MAPPINGS.get(cp);
            if (replacement == null) {
                result.write(text, i, width);
            } else {
                result.writeBytes(replacement.getBytes(StandardCharsets.UTF_8));
            }
            i += width;
        }
        return result.toByteArray();
    }

    private static int utf8Width(int first) {
        if (first < 0x80) return 1;
        if (first >= 0xc2 && first <= 0xdf) return 2;
        if (first >= 0xe0 && first <= 0xef) return 3;
        if (first >= 0xf0 && first <= 0xf4) return 4;
        return 0;
    }

    private static int decode(byte[] text, int offset, int first, int width) {
        if (width == 1) return first;
        if (width == 0 || width > text.length - offset) return -1;
        int cp = first & (0x7f >> width);
        for (int i = 1; i < width; i++) {
            int next = Byte.toUnsignedInt(text[offset + i]);
            if ((next & 0xc0) != 0x80) return -1;
            cp = (cp << 6) | (next & 0x3f);
        }
        int minimum = width == 2 ? 0x80 : width == 3 ? 0x800 : 0x10000;
        return cp < minimum || cp > 0x10ffff || (cp >= 0xd800 && cp <= 0xdfff) ? -1 : cp;
    }

    private static Map<Integer, String> loadMappings() {
        Map<Integer, String> mappings = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                GbStrings.class.getResourceAsStream("unicode-16-uppercase.txt")), StandardCharsets.US_ASCII))) {
            for (String line; (line = reader.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                for (String entry : line.split(" ")) {
                    String[] hex = entry.split("[:+]");
                    StringBuilder replacement = new StringBuilder();
                    for (int i = 1; i < hex.length; i++) {
                        replacement.appendCodePoint(Integer.parseInt(hex[i], 16));
                    }
                    mappings.put(Integer.parseInt(hex[0], 16), replacement.toString());
                }
            }
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        return Map.copyOf(mappings);
    }
}
