package org.gbasic.migration.runtime;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The source's two text serializers (src/eval.c encode_value_to_builder,
 * decode_parse_value): {@code encode}/{@code decode}, the dialect that spells
 * nothing, unknown, inf and nan so a value round-trips, and {@code json_encode},
 * strict RFC 8259 that refuses what JSON cannot hold. Values are String,
 * Boolean, GbNumber, Double, List, ordered Map and GbPrint.Missing.
 */
public final class GbCodec {
    private static final double NEGATIVE_NAN = Double.longBitsToDouble(0xfff8000000000000L);
    private static final String ENCODE_REFUSED =
            "encode supports numbers, strings, booleans, nothing, unknown, arrays, and records";
    private static final String JSON_REFUSED = "json_encode supports numbers, strings, booleans, "
            + "nothing, arrays, and records; live and typed values "
            + "(dates, money, durations, files, functions, handles) have no JSON representation";

    private GbCodec() {}

    public static String encode(Object value) {
        StringBuilder out = new StringBuilder();
        write(out, value, false);
        return out.toString();
    }

    public static String jsonEncode(Object value) {
        StringBuilder out = new StringBuilder();
        write(out, value, true);
        return out.toString();
    }

    public static boolean jsonEncodable(Object value) {
        return encodable(value, 0);
    }

    private static boolean encodable(Object value, int depth) {
        if (depth > 256) {
            return false;
        }
        if (value == GbPrint.Missing.NOTHING || value instanceof Boolean || value instanceof String) {
            return true;
        }
        if (isNumber(value)) {
            return Double.isFinite(doubleOf(value));
        }
        if (value instanceof List<?> list) {
            for (Object item : list) {
                if (!encodable(item, depth + 1)) {
                    return false;
                }
            }
            return true;
        }
        if (value instanceof Map<?, ?> record) {
            for (Object item : record.values()) {
                if (!encodable(item, depth + 1)) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    private static boolean isNumber(Object value) {
        return value instanceof GbNumber || value instanceof Double || value instanceof Integer
                || value instanceof Long;
    }

    private static double doubleOf(Object value) {
        return value instanceof GbNumber n ? n.doubleValue() : ((Number) value).doubleValue();
    }

    private static void write(StringBuilder out, Object value, boolean json) {
        if (value == GbPrint.Missing.NOTHING) {
            out.append(json ? "null" : "nothing");
        } else if (value == GbPrint.Missing.UNKNOWN) {
            if (json) {
                throw new GbError("json_encode: `unknown` has no JSON representation; "
                        + "omit the field or replace it with nothing (null)");
            }
            out.append("unknown");
        } else if (isNumber(value)) {
            if (json && !Double.isFinite(doubleOf(value))) {
                throw new GbError("json_encode: NaN and infinity have no JSON representation");
            }
            out.append(GbPrint.format(value));
        } else if (value instanceof String s) {
            quote(out, s);
        } else if (value instanceof Boolean b) {
            out.append(b ? "true" : "false");
        } else if (value instanceof List<?> list) {
            out.append('[');
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) {
                    out.append(',');
                }
                write(out, list.get(i), json);
            }
            out.append(']');
        } else if (value instanceof Map<?, ?> record) {
            out.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> field : record.entrySet()) {
                if (!first) {
                    out.append(',');
                }
                first = false;
                quote(out, (String) field.getKey());
                out.append(':');
                write(out, field.getValue(), json);
            }
            out.append('}');
        } else {
            throw new GbError(json ? JSON_REFUSED : ENCODE_REFUSED);
        }
    }

    private static void quote(StringBuilder out, String text) {
        out.append('"');
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\t' -> out.append("\\t");
                case '\r' -> out.append("\\r");
                default -> {
                    if (ch < 0x20) {
                        out.append(String.format("\\u%04x", (int) ch));
                    } else {
                        out.append(ch);
                    }
                }
            }
        }
        out.append('"');
    }

    /** decode(text): the lenient dialect reader; errors name the byte offset. */
    public static Object decode(String text) {
        return decode(GbText.encodeUtf8(text));
    }

    public static Object decode(byte[] text) {
        return new Decoder(text, false).document();
    }

    /** The strict wire reader (json_strict_decode): a value, or why the text is not JSON. */
    public record JsonResult(Object value, String why) {
        public boolean ok() {
            return why == null;
        }
    }

    public static JsonResult decodeJson(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < bytes.length; i++) {
            if (bytes[i] == 0) {
                return new JsonResult(null, "a NUL byte at byte " + i + "; JSON text holds none");
            }
        }
        Decoder decoder = new Decoder(bytes, true);
        try {
            Object value = decoder.value();
            decoder.skipSpace();
            if (decoder.pos < bytes.length) {
                return new JsonResult(null, "text after the JSON value at byte " + decoder.pos);
            }
            return new JsonResult(value, null);
        } catch (GbError e) {
            return new JsonResult(null, e.getMessage().substring("decode error: ".length()));
        }
    }

    private static final class Decoder {
        private final byte[] text;
        private final boolean jsonOnly;
        private int pos;

        Decoder(byte[] text, boolean jsonOnly) {
            this.text = text;
            this.jsonOnly = jsonOnly;
            if (text.length >= 3 && (text[0] & 0xff) == 0xef && (text[1] & 0xff) == 0xbb
                    && (text[2] & 0xff) == 0xbf) {
                pos = 3;
            }
        }

        Object document() {
            Object result = value();
            skipSpace();
            if (pos < text.length) {
                throw error("unexpected trailing text");
            }
            return result;
        }

        private int peek() {
            return pos < text.length ? text[pos] & 0xff : 0;
        }

        private GbError error(String message) {
            return new GbError("decode error: " + message + " at byte " + pos);
        }

        private void skipSpace() {
            while (pos < text.length && isSpace(peek())) {
                pos++;
            }
        }

        private static boolean isSpace(int ch) {
            return ch == ' ' || ch == '\t' || ch == '\n' || ch == 0x0b || ch == '\f' || ch == '\r';
        }

        private boolean match(String word) {
            byte[] w = word.getBytes(StandardCharsets.US_ASCII);
            if (pos + w.length > text.length) {
                return false;
            }
            for (int i = 0; i < w.length; i++) {
                if (text[pos + i] != w[i]) {
                    return false;
                }
            }
            pos += w.length;
            return true;
        }

        private Object value() {
            skipSpace();
            int ch = peek();
            if (ch == '"') {
                return string();
            }
            if (ch == '[') {
                return array();
            }
            if (ch == '{') {
                return record();
            }
            if (match("true")) {
                return Boolean.TRUE;
            }
            if (match("false")) {
                return Boolean.FALSE;
            }
            if (!jsonOnly && match("nothing") || match("null")) {
                return GbPrint.Missing.NOTHING;
            }
            if (!jsonOnly && match("unknown")) {
                return GbPrint.Missing.UNKNOWN;
            }
            if (jsonOnly) {
                if (ch == '-' || (ch >= '0' && ch <= '9')) {
                    return strictNumber();
                }
                throw error("expected value");
            }
            if (match("-inf")) {
                return GbNumber.inexact(Double.NEGATIVE_INFINITY);
            }
            if (match("inf")) {
                return GbNumber.inexact(Double.POSITIVE_INFINITY);
            }
            if (match("-nan")) {
                return GbNumber.inexact(NEGATIVE_NAN);
            }
            if (match("nan")) {
                return GbNumber.inexact(Double.NaN);
            }
            if (ch == '-' || ch == '+' || ch == '.' || (ch >= '0' && ch <= '9')) {
                return number();
            }
            throw error("expected value");
        }

        private Object number() {
            int start = pos;
            int at = pos;
            if (at < text.length && (text[at] == '-' || text[at] == '+')) {
                at++;
            }
            int digits = 0;
            while (at < text.length && isDigit(text[at])) {
                at++;
                digits++;
            }
            if (at < text.length && text[at] == '.') {
                at++;
                while (at < text.length && isDigit(text[at])) {
                    at++;
                    digits++;
                }
            }
            if (digits == 0) {
                throw error("invalid number");
            }
            if (at < text.length && (text[at] == 'e' || text[at] == 'E')) {
                int e = at + 1;
                if (e < text.length && (text[e] == '-' || text[e] == '+')) {
                    e++;
                }
                if (e < text.length && isDigit(text[e])) {
                    while (e < text.length && isDigit(text[e])) {
                        e++;
                    }
                    at = e;
                }
            }
            String token = new String(text, start, at - start, StandardCharsets.US_ASCII);
            double binary = Double.parseDouble(token);
            // strtod's ERANGE: overflow, or underflow of a non-zero mantissa
            if (Double.isInfinite(binary) || (binary == 0.0 && hasNonZeroMantissa(token))) {
                throw error("invalid number");
            }
            pos = at;
            return GbNumber.parse(token);
        }

        private Object strictNumber() {
            int start = pos;
            if (peek() == '-') {
                pos++;
            }
            if (peek() == '0') {
                pos++;
                if (isDigit(peek())) {
                    throw error("invalid JSON number");
                }
            } else if (peek() >= '1' && peek() <= '9') {
                while (isDigit(peek())) {
                    pos++;
                }
            } else {
                throw error("invalid JSON number");
            }
            if (peek() == '.') {
                pos++;
                if (!isDigit(peek())) {
                    throw error("invalid JSON number");
                }
                while (isDigit(peek())) {
                    pos++;
                }
            }
            if (peek() == 'e' || peek() == 'E') {
                pos++;
                if (peek() == '+' || peek() == '-') {
                    pos++;
                }
                if (!isDigit(peek())) {
                    throw error("invalid JSON number");
                }
                while (isDigit(peek())) {
                    pos++;
                }
            }
            String token = new String(text, start, pos - start, StandardCharsets.US_ASCII);
            double binary = Double.parseDouble(token);
            if (Double.isInfinite(binary) || (binary == 0.0 && hasNonZeroMantissa(token))) {
                throw error("invalid JSON number");
            }
            return GbNumber.parse(token);
        }

        private static boolean isDigit(int ch) {
            return ch >= '0' && ch <= '9';
        }

        private static boolean hasNonZeroMantissa(String token) {
            int e = Math.max(token.indexOf('e'), token.indexOf('E'));
            String mantissa = e < 0 ? token : token.substring(0, e);
            return mantissa.chars().anyMatch(c -> c >= '1' && c <= '9');
        }

        private String string() {
            if (peek() != '"') {
                throw error("expected string");
            }
            pos++;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            while (pos < text.length) {
                int ch = text[pos++] & 0xff;
                if (ch == '"') {
                    return jsonOnly ? out.toString(StandardCharsets.UTF_8) : GbText.decodeUtf8(out.toByteArray());
                }
                if (ch != '\\') {
                    if (jsonOnly && ch < 0x20) {
                        throw error("unescaped control character");
                    }
                    out.write(ch);
                    continue;
                }
                if (pos >= text.length) {
                    throw error("unterminated escape sequence");
                }
                int esc = text[pos++] & 0xff;
                switch (esc) {
                    case 'n' -> out.write('\n');
                    case 't' -> out.write('\t');
                    case 'r' -> out.write('\r');
                    case 'b' -> out.write('\b');
                    case 'f' -> out.write('\f');
                    case '"', '\\', '/' -> out.write(esc);
                    case 'u' -> {
                        int cp = hex4();
                        if (cp >= 0xd800 && cp <= 0xdbff) {
                            if (peek() != '\\' || pos + 1 >= text.length || text[pos + 1] != 'u') {
                                throw error("invalid unicode surrogate pair");
                            }
                            pos += 2;
                            int low = hex4();
                            if (low < 0xdc00 || low > 0xdfff) {
                                throw error("invalid unicode surrogate pair");
                            }
                            cp = 0x10000 + ((cp - 0xd800) << 10) + (low - 0xdc00);
                        } else if (cp >= 0xdc00 && cp <= 0xdfff) {
                            throw error("invalid unicode surrogate pair");
                        }
                        byte[] utf8 = new String(Character.toChars(cp)).getBytes(StandardCharsets.UTF_8);
                        out.write(utf8, 0, utf8.length);
                    }
                    default -> throw error("invalid escape sequence");
                }
            }
            throw error("unterminated string");
        }

        private int hex4() {
            int value = 0;
            for (int i = 0; i < 4; i++) {
                int digit = pos < text.length ? Character.digit(text[pos], 16) : -1;
                pos++;
                if (digit < 0) {
                    throw error("invalid unicode escape");
                }
                value = value * 16 + digit;
            }
            return value;
        }

        private List<Object> array() {
            pos++;
            List<Object> items = new ArrayList<>();
            skipSpace();
            if (peek() == ']') {
                pos++;
                return items;
            }
            while (true) {
                items.add(value());
                skipSpace();
                if (peek() == ',') {
                    pos++;
                    skipSpace();
                    continue;
                }
                if (peek() == ']') {
                    pos++;
                    return items;
                }
                throw error("expected ',' or ']'");
            }
        }

        private Map<String, Object> record() {
            pos++;
            Map<String, Object> fields = new LinkedHashMap<>();
            skipSpace();
            if (peek() == '}') {
                pos++;
                return fields;
            }
            while (true) {
                int keyAt = pos;
                String key = string();
                if (fields.containsKey(key)) {
                    pos = keyAt;
                    String shown = key.length() > 60 ? key.substring(0, 60) : key;
                    throw error("the key \"" + shown + "\" is written twice in one object");
                }
                skipSpace();
                if (peek() != ':') {
                    throw error("expected ':'");
                }
                pos++;
                fields.put(key, value());
                skipSpace();
                if (peek() == ',') {
                    pos++;
                    skipSpace();
                    continue;
                }
                if (peek() == '}') {
                    pos++;
                    return fields;
                }
                throw error("expected ',' or '}'");
            }
        }
    }
}
