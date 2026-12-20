package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Notation {
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final String PUNCTUATION = "{}[]:,";
    private static final String HEX = "0123456789ABCDEF";

    private Notation() {}

    public record FileRef(String path) {
        public FileRef {
            NotationScalars.checkPath("file", path);
        }
    }

    public record DirRef(String path) {
        public DirRef {
            NotationScalars.checkPath("dir", path);
        }
    }

    public record LiveHandle(String type, String display) {}

    public record RegisteredCurrency(Money.Unit unit, boolean historical) {}

    public record Warning(int code, String message) {}

    public static String toText(Object value) {
        if (value instanceof Map<?, ?> record) return record(record, 0) + "\n";
        if (value instanceof List<?> items) {
            String tag = arrayTag(items);
            return (tag.isEmpty() ? "" : prefix(tag)) + array(items, 0, tag) + "\n";
        }
        throw error("the document root must be a record or an array; got " + type(value));
    }

    public static Object fromText(Object text) {
        return fromText(text, Map.of(), Notation::printWarning);
    }

    public static Object fromText(Object text, Map<String, RegisteredCurrency> currencies, Consumer<Warning> warning) {
        if (!(text instanceof String source)) {
            throw new IllegalArgumentException("byte_count: argument must be a string");
        }
        return new Parser(tokens(source), currencies, warning).document();
    }

    public static Map<String, Object> tryFromText(Object text) {
        return tryFromText(text, Map.of(), Notation::printWarning);
    }

    private static void printWarning(Warning warning) {
        System.err.println("warning: " + warning.message() + " [" + warning.code() + "]");
    }

    public static Map<String, Object> tryFromText(Object text, Map<String, RegisteredCurrency> currencies,
                                                   Consumer<Warning> warning) {
        try {
            return result(true, fromText(text, currencies, warning), "");
        } catch (IllegalArgumentException e) {
            return result(false, NOTHING, e.getMessage());
        }
    }

    private static Map<String, Object> result(boolean ok, Object value, String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", ok);
        result.put("value", value);
        result.put("message", message);
        return Collections.unmodifiableMap(result);
    }

    private static String quote(String text) {
        StringBuilder result = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case 0 -> result.append("\\u{0}");
                case '\n' -> result.append("\\n");
                case '\t' -> result.append("\\t");
                case '\\', '"' -> result.append('\\').append(c);
                default -> {
                    if (c < 32 || c == 127) {
                        result.append("\\u{").append(HEX.charAt(c / 16)).append(HEX.charAt(c % 16)).append('}');
                    } else {
                        result.append(c);
                    }
                }
            }
        }
        return result.append('"').toString();
    }

    private static String tag(Object value) {
        if (value instanceof Money money) return money.currency().code();
        if (value instanceof GbDateTime datetime) {
            String text = datetimeText(datetime);
            int colon = text.indexOf(':');
            if (colon >= 0 && text.indexOf('-') < 0) return "time";
            return colon >= 0 && text.indexOf(':', colon + 1) >= 0 ? "datetime" : "date";
        }
        if (value instanceof GbDuration) return "duration";
        if (value instanceof FileRef) return "file";
        if (value instanceof DirRef) return "dir";
        return "";
    }

    private static String taggedText(Object value) {
        if (value instanceof Money money) return money.amount().stripTrailingZeros().toPlainString();
        if (value instanceof GbDateTime datetime) return datetimeText(datetime);
        if (value instanceof FileRef file) return file.path();
        if (value instanceof DirRef dir) return dir.path();
        return value.toString();
    }

    private static String datetimeText(GbDateTime datetime) {
        String text = datetime.toString();
        int year = datetime.value().getYear();
        if (datetime.timeOnly() || year >= 0 && year <= 9999) return text;
        int month = text.indexOf('-', 1);
        return String.format(Locale.ROOT, "%04d", year) + (month < 0 ? "" : text.substring(month));
    }

    private static String type(Object value) {
        if (value == NOTHING || value == UNKNOWN) return value.toString();
        if (value instanceof List<?>) return "array";
        if (value instanceof Map<?, ?>) return "record";
        if (value instanceof String) return "string";
        if (value instanceof Boolean) return "boolean";
        if (value instanceof GbNumber || value instanceof Number) return "number";
        if (value instanceof Money) return "money";
        if (value instanceof GbDateTime) return "datetime";
        if (value instanceof LiveHandle handle) return handle.type();
        String tag = tag(value);
        return tag.isEmpty() ? (value == null ? "null" : value.getClass().getSimpleName()) : tag;
    }

    private static String scalar(Object value) {
        if (value instanceof String text) return quote(text);
        if (value instanceof GbNumber || value instanceof Boolean || value == NOTHING || value == UNKNOWN
                || value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long) {
            return value.toString();
        }
        if (value instanceof Double || value instanceof Float) {
            return GbPrint.formatDouble(((Number) value).doubleValue());
        }
        if (value instanceof BigDecimal || value instanceof BigInteger) {
            return GbNumber.parse(value.toString()).toString();
        }
        String display = value instanceof LiveHandle handle ? handle.display() : String.valueOf(value);
        throw error("a " + type(value) + " value cannot be written as text (" + display
                + ") -- it is a live handle rather than data, and writing it would read back as a string");
    }

    private static String commonTag(List<?> items) {
        String found = "";
        for (Object item : items) {
            String here = item instanceof List<?> nested ? (nested.isEmpty() ? found : commonTag(nested)) : tag(item);
            if (here.isEmpty() || !found.isEmpty() && !found.equals(here)) return "";
            found = here;
        }
        return found;
    }

    private static String arrayTag(List<?> items) {
        String common = commonTag(items);
        if (!common.isEmpty() || items.size() < 2) return common;
        Map<String, Integer> frequencies = new LinkedHashMap<>();
        for (Object item : items) {
            String tag = tag(item);
            if (tag.isEmpty()) return "";
            frequencies.merge(tag, 1, Integer::sum);
        }
        String best = "";
        int count = 1;
        for (var entry : frequencies.entrySet()) {
            if (entry.getValue() > count) {
                count = entry.getValue();
                best = entry.getKey();
            }
        }
        return best;
    }

    private static String prefix(String tag) {
        return "{" + tag + "}: ";
    }

    private static String value(Object value, int depth, String carried) {
        if (value instanceof List<?> items) {
            String mine = arrayTag(items);
            return !mine.isEmpty() && !mine.equals(carried)
                    ? prefix(mine) + array(items, depth, mine) : array(items, depth, carried);
        }
        if (value instanceof Map<?, ?> fields) return record(fields, depth);
        String tag = tag(value);
        if (tag.isEmpty()) return scalar(value);
        return (tag.equals(carried) ? "" : prefix(tag)) + quote(taggedText(value));
    }

    private static String array(List<?> items, int depth, String carried) {
        String mine = arrayTag(items);
        String inner = mine.isEmpty() ? carried : mine;
        List<String> parts = new ArrayList<>(items.size());
        for (Object item : items) parts.add(value(item, depth + 1, inner));
        return layout("[", "]", parts, depth);
    }

    private static String record(Map<?, ?> fields, int depth) {
        List<String> parts = new ArrayList<>(fields.size());
        for (var field : fields.entrySet()) {
            if (!(field.getKey() instanceof String key)) {
                throw error("a record field name must be a string");
            }
            String head = IDENTIFIER.matcher(key).matches() ? key : quote(key);
            Object item = field.getValue();
            String tag = item instanceof List<?> items ? arrayTag(items) : tag(item);
            String content;
            if (item instanceof List<?> items) content = array(items, depth + 1, tag);
            else if (item instanceof Map<?, ?> nested) content = record(nested, depth + 1);
            else content = tag.isEmpty() ? scalar(item) : quote(taggedText(item));
            parts.add(head + (tag.isEmpty() ? ": " : " " + prefix(tag)) + content);
        }
        return layout("{", "}", parts, depth);
    }

    private static String layout(String open, String close, List<String> parts, int depth) {
        if (parts.isEmpty()) return open + close;
        String one = open + " " + String.join(", ", parts) + " " + close;
        if (one.indexOf('\n') < 0 && one.codePointCount(0, one.length()) + 2 * depth <= 72) return one;
        String pad = "  ".repeat(depth + 1);
        return open + "\n" + pad + String.join(",\n" + pad, parts) + "\n" + "  ".repeat(depth) + close;
    }

    private enum Kind { PUNCT, WORD, NUMBER, STRING, END }

    private record Token(Kind kind, String text, int line, int column) {
        boolean is(String punct) {
            return kind == Kind.PUNCT && text.equals(punct);
        }

        IllegalArgumentException fail(String message) {
            return error(message + " at line " + line + ", column " + column);
        }
    }

    private static IllegalArgumentException error(String message) {
        return new IllegalArgumentException("notation: " + message);
    }

    private static boolean whitespace(char c) {
        return c == ' ' || c == '\t' || c == '\r' || c == '\n';
    }

    private static int byteLength(String text, int from, int to) {
        int bytes = 0;
        for (int i = from; i < to; ) {
            int c = text.codePointAt(i);
            bytes += c < 0x80 ? 1 : c < 0x800 ? 2 : c < 0x10000 ? 3 : 4;
            i += Character.charCount(c);
        }
        return bytes;
    }

    private static List<Token> tokens(String text) {
        List<Token> tokens = new ArrayList<>();
        int line = 1, col = 1, i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '\n') {
                line++;
                col = 1;
                i++;
            } else if (whitespace(c)) {
                i++;
                col++;
            } else if (c == '\'') {
                int start = i;
                while (i < text.length() && text.charAt(i) != '\n') i++;
                col += byteLength(text, start, i);
            } else if (c == '"') {
                Token position = new Token(Kind.STRING, "", line, col);
                ReadString read = readString(text, i + 1, position);
                tokens.add(new Token(Kind.STRING, read.text(), line, col));
                col += byteLength(text, i, read.next());
                i = read.next();
            } else if (PUNCTUATION.indexOf(c) >= 0) {
                tokens.add(new Token(Kind.PUNCT, String.valueOf(c), line, col++));
                i++;
            } else {
                int start = i++;
                while (i < text.length() && !whitespace(text.charAt(i))
                        && PUNCTUATION.indexOf(text.charAt(i)) < 0 && text.charAt(i) != '"' && text.charAt(i) != '\'') i++;
                String word = text.substring(start, i);
                Kind kind = (c >= '0' && c <= '9') || (c == '-' && word.length() > 1) ? Kind.NUMBER : Kind.WORD;
                tokens.add(new Token(kind, word, line, col));
                col += byteLength(text, start, i);
            }
        }
        tokens.add(new Token(Kind.END, "", line, col));
        return tokens;
    }

    private record ReadString(String text, int next) {}

    private static ReadString readString(String text, int i, Token position) {
        StringBuilder result = new StringBuilder();
        while (i < text.length()) {
            char c = text.charAt(i++);
            if (c == '"') return new ReadString(result.toString(), i);
            if (c != '\\') {
                result.append(c);
                continue;
            }
            if (i == text.length()) throw position.fail("unterminated escape");
            switch (text.charAt(i++)) {
                case 'n' -> result.append('\n');
                case 't' -> result.append('\t');
                case '"' -> result.append('"');
                case '\\' -> result.append('\\');
                case 'u' -> {
                    if (i == text.length() || text.charAt(i) != '{') throw position.fail("\\u must be followed by {");
                    int end = text.indexOf('}', i + 1);
                    if (end < 0) throw position.fail("unterminated \\u{...}");
                    result.appendCodePoint(NotationScalars.codepoint(text.substring(i + 1, end)));
                    i = end + 1;
                }
                default -> throw position.fail("unknown escape");
            }
        }
        throw position.fail("unterminated string");
    }

    private static final class Parser {
        private final List<Token> tokens;
        private final Map<String, RegisteredCurrency> currencies;
        private final Consumer<Warning> warning;
        private int at;

        Parser(List<Token> tokens, Map<String, RegisteredCurrency> currencies, Consumer<Warning> warning) {
            this.tokens = tokens;
            this.currencies = currencies;
            this.warning = warning;
        }

        private Token token(int ahead) {
            if (at + ahead >= tokens.size()) throw new IllegalArgumentException("array index out of range");
            return tokens.get(at + ahead);
        }

        private boolean elementTag() {
            return token(0).is("{") && token(1).kind() == Kind.WORD && token(2).is("}");
        }

        Object document() {
            Token first = token(0);
            if (first.kind() == Kind.END) throw error("the document is empty; the root must be a record or an array");
            if (!first.is("{") && !first.is("["))
                throw first.fail("the document root must be a record or an array,");
            boolean tagged = elementTag();
            Object result = value("");
            if (tagged && !(result instanceof List<?>)) throw error("the document root must be a record or an array");
            if (token(0).kind() != Kind.END) throw token(0).fail("trailing content");
            return result;
        }

        private Object value(String tag) {
            Token next = token(0);
            if (elementTag()) {
                String override = token(1).text();
                at += 3;
                want(":");
                return value(override);
            }
            if (next.is("{")) return record();
            if (next.is("[")) return array(tag);
            if (next.kind() == Kind.PUNCT || next.kind() == Kind.END) throw next.fail("expected a value");
            at++;
            if (!tag.isEmpty()) {
                try {
                    return NotationScalars.apply(tag, next.text(), currencies, warning);
                } catch (IllegalArgumentException e) {
                    throw next.fail(e.getMessage());
                }
            }
            if (next.kind() == Kind.STRING) return next.text();
            return switch (next.text()) {
                case "nothing" -> NOTHING;
                case "unknown" -> UNKNOWN;
                case "true" -> true;
                case "false" -> false;
                default -> NotationScalars.number(next.text());
            };
        }

        private Object array(String tag) {
            want("[");
            if (take("]")) return List.of();
            List<Object> result = new ArrayList<>();
            do {
                result.add(value(tag));
            } while (comma("]"));
            close("]");
            return List.copyOf(result);
        }

        private Object record() {
            want("{");
            Map<String, Object> result = new LinkedHashMap<>();
            if (take("}")) return Collections.unmodifiableMap(result);
            do {
                Token key = token(0);
                if (key.kind() == Kind.PUNCT || key.kind() == Kind.END) throw key.fail("expected a field name");
                at++;
                String tag = "";
                if (token(0).is("{")) {
                    Token start = token(0);
                    at++;
                    if (token(0).kind() != Kind.WORD) throw start.fail("expected a type tag");
                    tag = token(0).text();
                    at++;
                    want("}");
                }
                want(":");
                result.put(key.text(), value(tag));
            } while (comma("}"));
            close("}");
            return Collections.unmodifiableMap(result);
        }

        private boolean comma(String end) {
            Token comma = token(0);
            if (!take(",")) return false;
            if (token(0).is(end)) throw comma.fail("a trailing comma before '" + end + "'");
            return true;
        }

        private boolean take(String punctuation) {
            if (!token(0).is(punctuation)) return false;
            at++;
            return true;
        }

        private void want(String punctuation) {
            if (!take(punctuation)) throw token(0).fail("expected '" + punctuation + "'");
        }

        private void close(String punctuation) {
            if (!take(punctuation)) throw token(0).fail("expected ',' or '" + punctuation + "'");
        }
    }
}
