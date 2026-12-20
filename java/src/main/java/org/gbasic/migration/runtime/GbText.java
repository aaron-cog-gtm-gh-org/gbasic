package org.gbasic.migration.runtime;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

public final class GbText {
    private GbText() {}

    public static String trim(String text) {
        int start = 0;
        int end = text.length();
        while (start < end && asciiWhitespace(text.charAt(start))) {
            start++;
        }
        while (end > start && asciiWhitespace(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(start, end);
    }

    private static boolean asciiWhitespace(char ch) {
        return ch == ' ' || (ch >= '\t' && ch <= '\r');
    }

    public static List<String> splitLiteral(String text, String delimiter) {
        if (delimiter.isEmpty()) {
            throw new IllegalArgumentException("split separator cannot be empty");
        }
        return List.of(text.split(Pattern.quote(delimiter), -1));
    }

    public static String chr(int codepoint) {
        if (!Character.isValidCodePoint(codepoint)
                || codepoint >= Character.MIN_SURROGATE && codepoint <= Character.MAX_SURROGATE) {
            throw new IllegalArgumentException("chr: expected a Unicode scalar value");
        }
        return Character.toString(codepoint);
    }

    public static int code(String text) {
        if (text.isEmpty()) {
            throw new IllegalArgumentException("code: string must not be empty");
        }
        return text.codePointAt(0);
    }

    public static int byteCount(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }

    public static int byteAt(String text, int index) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        if (index < 0 || index >= bytes.length) {
            throw new IllegalArgumentException("byte_at: index out of range");
        }
        return Byte.toUnsignedInt(bytes[index]);
    }

    public static byte[] fromBytes(int... values) {
        byte[] bytes = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            if (values[i] < 0 || values[i] > 255) {
                throw new IllegalArgumentException("from_bytes: every element must be a byte value 0..255");
            }
            bytes[i] = (byte) values[i];
        }
        return bytes;
    }

    public static String encodeString(String text) {
        return GbPrint.quote(text);
    }

    public static String decodeString(String encoded) {
        String text = trim(encoded);
        int end = text.length() - 1;
        if (end < 1 || text.charAt(0) != '"' || text.charAt(end) != '"') {
            throw new IllegalArgumentException("decode: expected a quoted string");
        }
        StringBuilder decoded = new StringBuilder();
        for (int i = 1; i < end; i++) {
            char ch = text.charAt(i);
            if (ch == '"' || ch == 0) {
                throw new IllegalArgumentException("decode: invalid quoted string");
            }
            if (ch != '\\') {
                decoded.append(ch);
                continue;
            }
            if (++i == end) {
                throw new IllegalArgumentException("decode: unterminated escape sequence");
            }
            char escaped = text.charAt(i);
            switch (escaped) {
                case '\\', '"', '/' -> decoded.append(escaped);
                case 'b' -> decoded.append('\b');
                case 'f' -> decoded.append('\f');
                case 'n' -> decoded.append('\n');
                case 'r' -> decoded.append('\r');
                case 't' -> decoded.append('\t');
                case 'u' -> {
                    char unit = hexUnit(text, i + 1, end);
                    i += 4;
                    if (Character.isHighSurrogate(unit)) {
                        if (i + 6 >= end || !text.startsWith("\\u", i + 1)) {
                            throw new IllegalArgumentException("decode: invalid unicode surrogate pair");
                        }
                        char low = hexUnit(text, i + 3, end);
                        if (!Character.isLowSurrogate(low)) {
                            throw new IllegalArgumentException("decode: invalid unicode surrogate pair");
                        }
                        decoded.append(unit).append(low);
                        i += 6;
                    } else if (Character.isLowSurrogate(unit)) {
                        throw new IllegalArgumentException("decode: invalid unicode surrogate pair");
                    } else {
                        decoded.append(unit);
                    }
                }
                default -> throw new IllegalArgumentException("decode: invalid escape sequence");
            }
        }
        return decoded.toString();
    }

    private static char hexUnit(String text, int start, int end) {
        if (end - start < 4) {
            throw new IllegalArgumentException("decode: invalid unicode escape");
        }
        int unit = 0;
        for (int i = start; i < start + 4; i++) {
            char ch = text.charAt(i);
            int digit = ch < 128 ? Character.digit(ch, 16) : -1;
            if (digit < 0) {
                throw new IllegalArgumentException("decode: invalid unicode escape");
            }
            unit = 16 * unit + digit;
        }
        return (char) unit;
    }

    public static int length(String text) {
        return text.codePointCount(0, text.length());
    }

    public static String left(String text, int count) {
        return mid(text, 0, count);
    }

    public static String right(String text, int count) {
        return mid(text, length(text) - Math.max(count, 0));
    }

    public static String mid(String text, int start) {
        return mid(text, start, Integer.MAX_VALUE);
    }

    public static String mid(String text, int start, int count) {
        return mid(text, start, count, null);
    }

    public static String mid(String text, int start, int count, String replacement) {
        int size = length(text);
        int first = Math.min(Math.max(start, 0), size);
        int span = Math.min(Math.max(count, 0), size - first);
        int from = text.offsetByCodePoints(0, first);
        int to = text.offsetByCodePoints(from, span);
        return replacement == null ? text.substring(from, to)
                : text.substring(0, from) + replacement + text.substring(to);
    }

    public static String reverse(String text) {
        return new StringBuilder(text).reverse().toString();
    }

    public static Object find(String text, String needle) {
        int index = text.indexOf(needle);
        return index < 0 ? GbPrint.Missing.NOTHING : text.codePointCount(0, index);
    }
}
