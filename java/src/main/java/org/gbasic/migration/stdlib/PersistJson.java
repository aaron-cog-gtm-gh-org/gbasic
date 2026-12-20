package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

final class PersistJson {
    private static final Pattern NUMBER = Pattern.compile(
            "[+-]?(?:0[xX](?:[0-9a-fA-F]+(?:\\.[0-9a-fA-F]*)?|\\.[0-9a-fA-F]+)(?:[pP][+-]?[0-9]+)?"
            + "|(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?"
            + "|(?i:inf(?:inity)?|nan(?:\\([a-zA-Z0-9_]*\\))?))");

    private PersistJson() {}

    static final class Unencodable extends RuntimeException {}

    static final class Malformed extends RuntimeException {
        private Malformed(String message) {
            super(message);
        }
    }

    static String encode(Object value) {
        StringBuilder out = new StringBuilder();
        encode(value, out, 0);
        return out.toString();
    }

    private static void encode(Object value, StringBuilder out, int depth) {
        if (depth > 256) throw new Unencodable();
        if (value == NOTHING) {
            out.append("null");
        } else if (value instanceof Boolean || value instanceof Integer || value instanceof Long) {
            out.append(value);
        } else if (value instanceof String text) {
            quote(text, out);
        } else if (value instanceof BigDecimal n) {
            out.append(n.toPlainString());
        } else if (value instanceof GbNumber n && (n.kind() != GbNumber.Kind.INEXACT || Double.isFinite(n.doubleValue()))) {
            out.append(n);
        } else if (value instanceof Double n && Double.isFinite(n)) {
            out.append(GbPrint.formatDouble(n));
        } else if (value instanceof List<?> values) {
            out.append('[');
            boolean first = true;
            for (Object item : values) {
                if (!first) out.append(',');
                first = false;
                encode(item, out, depth + 1);
            }
            out.append(']');
        } else if (value instanceof Map<?, ?> fields) {
            out.append('{');
            boolean first = true;
            for (var field : fields.entrySet()) {
                if (!(field.getKey() instanceof String key)) throw new Unencodable();
                if (!first) out.append(',');
                first = false;
                quote(key, out);
                out.append(':');
                encode(field.getValue(), out, depth + 1);
            }
            out.append('}');
        } else {
            throw new Unencodable();
        }
    }

    private static void quote(String text, StringBuilder out) {
        out.append('"');
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\t' -> out.append("\\t");
                case '\r' -> out.append("\\r");
                default -> {
                    if (c < 0x20) out.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        out.append('"');
    }

    static Object decode(byte[] bytes) {
        return new Decoder(bytes).decode();
    }

    static Object decode(byte[] bytes, Function<String, Object> numberParser) {
        return new Decoder(bytes, numberParser).decode();
    }

    private static final class Frame {
        final Map<String, Object> fields;
        final List<Object> items;
        final char close;
        String key;

        Frame(char start) {
            fields = start == '{' ? new LinkedHashMap<>() : null;
            items = start == '[' ? new ArrayList<>() : null;
            close = start == '{' ? '}' : ']';
        }

        void add(Object value) {
            if (fields == null) items.add(value);
            else fields.put(key, value);
        }

        Object finish() {
            return fields == null ? Collections.unmodifiableList(items) : Collections.unmodifiableMap(fields);
        }
    }

    private static final class Decoder {
        private final String text;
        private final Function<String, Object> numberParser;
        private int pos;

        Decoder(byte[] bytes) {
            this(bytes, null);
        }

        Decoder(byte[] bytes, Function<String, Object> numberParser) {
            this.numberParser = numberParser;
            int length = 0;
            while (length < bytes.length && bytes[length] != 0) length++;
            text = new String(bytes, 0, length, StandardCharsets.UTF_8);
            pos = text.startsWith("\uFEFF") ? 1 : 0;
        }

        Object decode() {
            var stack = new ArrayDeque<Frame>();
            Object value;
            while (true) {
                white();
                char c = peek();
                if (c == '[' || c == '{') {
                    if (stack.size() == 10000) throw error("maximum nesting depth exceeded");
                    pos++;
                    Frame next = new Frame(c);
                    white();
                    if (!take(next.close)) {
                        stack.push(next);
                        readKey(next);
                        continue;
                    }
                    value = next.finish();
                } else {
                    value = atom();
                }
                while (!stack.isEmpty()) {
                    Frame frame = stack.peek();
                    frame.add(value);
                    white();
                    if (take(',')) {
                        white();
                        readKey(frame);
                        break;
                    }
                    if (!take(frame.close)) throw error("expected ',' or '" + frame.close + "'");
                    value = stack.pop().finish();
                }
                if (stack.isEmpty()) {
                    white();
                    if (pos < text.length()) throw error("unexpected trailing text");
                    return value;
                }
            }
        }

        private void readKey(Frame frame) {
            if (frame.fields == null) return;
            int keyAt = pos;
            frame.key = string();
            if (frame.fields.containsKey(frame.key)) {
                pos = keyAt;
                byte[] utf8 = frame.key.getBytes(StandardCharsets.UTF_8);
                int n = 0;
                while (n < utf8.length && n < 60 && utf8[n] != 0) n++;
                String shown = new String(utf8, 0, n, StandardCharsets.UTF_8);
                throw error("the key \"" + shown + "\" is written twice in one object");
            }
            white();
            if (!take(':')) throw error("expected ':'");
        }

        private Object atom() {
            if (peek() == '"') return string();
            if (take("true")) return true;
            if (take("false")) return false;
            if (take("nothing") || take("null")) return NOTHING;
            if (take("unknown")) return UNKNOWN;
            if (take("-inf")) return GbNumber.inexact(Double.NEGATIVE_INFINITY);
            if (take("inf")) return GbNumber.inexact(Double.POSITIVE_INFINITY);
            if (take("-nan")) return GbNumber.inexact(Double.longBitsToDouble(0xfff8000000000000L));
            if (take("nan")) return GbNumber.inexact(Double.NaN);
            char c = peek();
            if (c == '-' || c == '+' || c == '.' || (c >= '0' && c <= '9')) return number();
            throw error("expected value");
        }

        private Object number() {
            var matcher = NUMBER.matcher(text).region(pos, text.length());
            if (!matcher.lookingAt()) throw error("invalid number");
            String token = matcher.group();
            if (numberParser != null) {
                try {
                    Object value = numberParser.apply(token);
                    pos = matcher.end();
                    return value;
                } catch (NumberFormatException invalid) {
                    throw error("invalid number");
                }
            }
            String body = token.toLowerCase(Locale.ROOT).replaceFirst("^[+-]", "");
            double sign = token.charAt(0) == '-' ? -1 : 1;
            GbNumber number;
            if (body.startsWith("nan")) {
                number = GbNumber.inexact(Math.copySign(Double.NaN, sign));
            } else if (body.startsWith("inf")) {
                number = GbNumber.inexact(Math.copySign(Double.POSITIVE_INFINITY, sign));
            } else {
                boolean hex = body.startsWith("0x");
                if (hex) {
                    number = GbNumber.inexact(Double.parseDouble(body.contains("p") ? token : token + "p0"));
                } else {
                    number = GbNumber.parse(token);
                }
                double magnitude = Math.abs(number.doubleValue());
                String digits = body.substring(0, body.indexOf(hex ? 'p' : 'e') < 0
                        ? body.length() : body.indexOf(hex ? 'p' : 'e'));
                boolean nonzero = digits.chars().anyMatch(ch -> (ch >= '1' && ch <= '9')
                        || (hex && ch >= 'a' && ch <= 'f'));
                if (!Double.isFinite(magnitude) || (magnitude < Double.MIN_NORMAL && nonzero)) {
                    throw error("invalid number");
                }
            }
            pos = matcher.end();
            return number;
        }

        private String string() {
            if (!take('"')) throw error("expected string");
            StringBuilder out = new StringBuilder();
            while (pos < text.length()) {
                char c = text.charAt(pos++);
                if (c == '"') return out.toString();
                if (c != '\\') {
                    out.append(c);
                    continue;
                }
                if (pos == text.length()) {
                    pos++;
                    throw error("unterminated escape sequence");
                }
                switch (text.charAt(pos++)) {
                    case '"', '\\', '/' -> out.append(text.charAt(pos - 1));
                    case 'n' -> out.append('\n');
                    case 't' -> out.append('\t');
                    case 'r' -> out.append('\r');
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'u' -> {
                        char high = hexChar();
                        if (Character.isHighSurrogate(high)) {
                            if (!take("\\u")) throw error("invalid unicode surrogate pair");
                            char low = hexChar();
                            if (!Character.isLowSurrogate(low)) throw error("invalid unicode surrogate pair");
                            out.append(high).append(low);
                        } else {
                            if (Character.isLowSurrogate(high)) throw error("invalid unicode surrogate pair");
                            out.append(high);
                        }
                    }
                    default -> throw error("invalid escape sequence");
                }
            }
            throw error("unterminated string");
        }

        private char hexChar() {
            int value = 0;
            for (int i = 0; i < 4; i++) {
                char c = peek();
                pos++;
                int digit = c <= 127 ? Character.digit(c, 16) : -1;
                if (digit < 0) throw error("invalid unicode escape");
                value = 16 * value + digit;
            }
            return (char) value;
        }

        private boolean take(char expected) {
            if (peek() != expected) return false;
            pos++;
            return true;
        }

        private boolean take(String expected) {
            if (!text.startsWith(expected, pos)) return false;
            pos += expected.length();
            return true;
        }

        private char peek() {
            return pos < text.length() ? text.charAt(pos) : 0;
        }

        private void white() {
            while (peek() == ' ' || (peek() >= '\t' && peek() <= '\r')) pos++;
        }

        private Malformed error(String why) {
            String prefix = text.substring(0, Math.min(pos, text.length()));
            int offset = prefix.getBytes(StandardCharsets.UTF_8).length + Math.max(0, pos - text.length());
            int line = 1 + (int) prefix.chars().filter(c -> c == '\n').count();
            int column = 1 + prefix.substring(prefix.lastIndexOf('\n') + 1).getBytes(StandardCharsets.UTF_8).length;
            return new Malformed(why + " at byte " + offset + " (line " + line + ", column " + column + ")");
        }
    }
}
