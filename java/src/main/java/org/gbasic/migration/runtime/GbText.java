package org.gbasic.migration.runtime;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.StringJoiner;
import java.util.regex.Pattern;

public final class GbText {
    private static final Pattern WORD = Pattern.compile("\\S+");

    private GbText() {}

    public static int len(String text) {
        return length(text);
    }

    public static String left(String text, long count) {
        return left(text, boundedIndex(count));
    }

    public static String right(String text, long count) {
        return right(text, boundedIndex(count));
    }

    public static String mid(String text, long start) {
        return mid(text, boundedIndex(start));
    }

    public static String mid(String text, long start, long count) {
        return mid(text, boundedIndex(start), boundedIndex(count));
    }

    private static int boundedIndex(long value) {
        return (int) Math.max(0, Math.min(value, Integer.MAX_VALUE));
    }

    public static String repeat(String text, long count) {
        return count <= 0 ? "" : text.repeat(Math.toIntExact(count));
    }

    public static String lower(String text) {
        return text.toLowerCase(Locale.ROOT);
    }

    public static String concat(Object... parts) {
        StringBuilder out = new StringBuilder();
        for (Object part : parts) {
            out.append(GbPrint.format(part));
        }
        return out.toString();
    }

    public static String trim(String text) {
        int start = 0;
        int end = text.length();
        while (start < end && isAsciiSpace(text.charAt(start))) {
            start++;
        }
        while (end > start && isAsciiSpace(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(start, end);
    }

    public static List<String> split(String text) {
        return WORD.matcher(text).results().map(match -> match.group()).toList();
    }

    public static List<String> split(String text, String separator) {
        if (separator.isEmpty()) {
            throw new IllegalArgumentException("split separator cannot be empty");
        }
        return List.of(text.split(Pattern.quote(separator), -1));
    }

    public static String chr(int scalar) {
        if (!Character.isValidCodePoint(scalar) || scalar >= 0xd800 && scalar <= 0xdfff) {
            throw new IllegalArgumentException("chr expects a Unicode scalar value");
        }
        return Character.toString(scalar);
    }

    public static int code(String text) {
        if (text.isEmpty()) {
            throw new IllegalArgumentException("code: string must not be empty");
        }
        return codeAt(text, 0);
    }

    public static OptionalInt find(String text, String needle) {
        int match = text.indexOf(needle);
        return match < 0 ? OptionalInt.empty() : OptionalInt.of(codePointCount(text, 0, match));
    }

    public static OptionalInt find(List<String> items, String needle) {
        int match = items.indexOf(needle);
        return match < 0 ? OptionalInt.empty() : OptionalInt.of(match);
    }

    public static String join(List<?> elements) {
        return join(elements, " ");
    }

    public static String join(List<?> elements, String separator) {
        StringJoiner result = new StringJoiner(separator);
        int index = 0;
        for (Object element : elements) {
            if (element instanceof GbPrint.Missing missing) {
                throw new IllegalArgumentException("join's element " + index + " is " + missing
                        + ", which has no text; give a missing value one first, as in default(x, \"\")");
            }
            if (!(element instanceof String || element instanceof GbNumber || element instanceof Integer
                    || element instanceof Long || element instanceof Double || element instanceof Boolean
                    || element instanceof GbDateTime || element instanceof GbDuration || element instanceof Money)) {
                String kind = element instanceof Map ? "a record" : element instanceof List ? "an array" : "unsupported";
                throw new IllegalArgumentException("join's element " + index + " is " + kind
                        + "; join takes text and simple values (a number, a date, money, a duration, true or false),"
                        + " so turn it into text first");
            }
            result.add(GbPrint.format(element));
            index++;
        }
        return result.toString();
    }

    public static int byteCount(String text) {
        return encodeUtf8(text).length;
    }

    public static int byteAt(String text, int index) {
        byte[] bytes = encodeUtf8(text);
        if (index < 0 || index >= bytes.length) {
            throw new IllegalArgumentException("byte_at: index out of range");
        }
        return Byte.toUnsignedInt(bytes[index]);
    }

    public static String decodeUtf8(byte[] input) {
        var bytes = ByteBuffer.wrap(input);
        var text = CharBuffer.allocate(bytes.remaining());
        var decoder = StandardCharsets.UTF_8.newDecoder();
        while (decoder.decode(bytes, text, true).isError()) {
            // Unpaired low surrogates cannot occur in valid UTF-8.
            text.put((char) (0xdc00 + Byte.toUnsignedInt(bytes.get())));
        }
        return text.flip().toString();
    }

    public static byte[] encodeUtf8(String text) {
        int start = 0;
        ByteArrayOutputStream output = null;
        for (int i = 0; i < text.length(); i++) {
            if (Character.isHighSurrogate(text.charAt(i)) && i + 1 < text.length()
                    && Character.isLowSurrogate(text.charAt(i + 1))) {
                i++;
            } else if (escapedByte(text.charAt(i)) >= 0) {
                if (output == null) output = new ByteArrayOutputStream();
                output.writeBytes(text.substring(start, i).getBytes(StandardCharsets.UTF_8));
                output.write(escapedByte(text.charAt(i)));
                start = i + 1;
            }
        }
        if (output == null) return text.getBytes(StandardCharsets.UTF_8);
        output.writeBytes(text.substring(start).getBytes(StandardCharsets.UTF_8));
        return output.toByteArray();
    }

    private static int escapedByte(char ch) {
        return ch >= 0xdc80 && ch <= 0xdcff ? ch - 0xdc00 : -1;
    }

    public static boolean hasEscapedBytes(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isHighSurrogate(text.charAt(i)) && i + 1 < text.length()
                    && Character.isLowSurrogate(text.charAt(i + 1))) i++;
            else if (escapedByte(text.charAt(i)) >= 0) return true;
        }
        return false;
    }

    private static int width(String text, int at, int end) {
        char ch = text.charAt(at);
        if (Character.isHighSurrogate(ch) && at + 1 < end && Character.isLowSurrogate(text.charAt(at + 1))) return 2;
        // Native character indexing checks continuation bytes but not the scalar range.
        int first = escapedByte(ch);
        if (first < 0xc0 || first >= 0xf8) return 1;
        int width = first < 0xe0 ? 2 : first < 0xf0 ? 3 : 4;
        if (end - at < width) return 1;
        for (int i = 1; i < width; i++) {
            int next = escapedByte(text.charAt(at + i));
            if (next < 0x80 || next >= 0xc0) return 1;
        }
        return width;
    }

    public static int codeAt(String text, int at) {
        int first = escapedByte(text.charAt(at));
        if (first < 0) return text.codePointAt(at);
        int width = width(text, at, text.length());
        if (width == 1) return first;
        int code = first & (0x7f >> width);
        for (int i = 1; i < width; i++) code = (code << 6) | (escapedByte(text.charAt(at + i)) & 0x3f);
        return code;
    }

    public static int[] characterOffsets(String text) {
        int[] offsets = new int[text.length() + 1];
        int count = 0;
        for (int at = 0; at < text.length(); at += width(text, at, text.length())) offsets[count++] = at;
        offsets[count++] = text.length();
        return Arrays.copyOf(offsets, count);
    }

    public static int codePointCount(String text, int start, int end) {
        int count = 0;
        for (int at = start; at < end; at += width(text, at, end)) count++;
        return count;
    }

    public static int offsetByCodePoints(String text, int start, int count) {
        int at = start;
        for (int i = 0; i < count && at < text.length(); i++) at += width(text, at, text.length());
        return at;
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
        return GbPrint.quoteScalar(text);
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
        return codePointCount(text, 0, text.length());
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
        int from = offsetByCodePoints(text, 0, first);
        int to = offsetByCodePoints(text, from, span);
        return replacement == null ? text.substring(from, to)
                : text.substring(0, from) + replacement + text.substring(to);
    }

    public static String reverse(String text) {
        return new StringBuilder(text).reverse().toString();
    }

    private static boolean isAsciiSpace(char value) {
        return value == ' ' || (value >= '\t' && value <= '\r');
    }
}
