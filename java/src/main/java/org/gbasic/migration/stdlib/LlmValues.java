package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

final class LlmValues {
    private static final Pattern JSON_NUMBER = Pattern.compile("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?");
    private LlmValues() {}

    static LinkedHashMap<String, Object> row(Object... pairs) {
        var out = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) out.put((String) pairs[i], pairs[i + 1]);
        return out;
    }

    static Map<String, Object> rec(Object... pairs) { return Collections.unmodifiableMap(row(pairs)); }
    static Object snapshot(Object v) {
        if (v instanceof Map<?, ?> map) {
            var out = row();
            map.forEach((key, item) -> out.put((String) key, snapshot(item)));
            return Collections.unmodifiableMap(out);
        }
        if (v instanceof List<?> list) return list.stream().map(LlmValues::snapshot).toList();
        return v;
    }
    static Map<String, Object> update(Map<String, ?> m, String key, Object value) {
        var out = new LinkedHashMap<String, Object>(m);
        out.put(key, snapshot(value));
        return Collections.unmodifiableMap(out);
    }
    static boolean has(Object v, String k) { return v instanceof Map<?, ?> m && m.containsKey(k); }
    static Object get(Object v, String k) { return v instanceof Map<?, ?> m && m.containsKey(k) ? m.get(k) : UNKNOWN; }
    static Object field(Object v, String k) {
        if (!(v instanceof Map<?, ?>)) throw error("field access expects a record");
        if (!has(v, k)) throw error("unknown record field: " + k);
        return get(v, k);
    }
    static Object at(Object v, int i) { return v instanceof List<?> a && i < a.size() ? a.get(i) : UNKNOWN; }
    static List<?> array(Object v) {
        if (v instanceof List<?> a) return a;
        throw error("for in expects an array, a file, an sql block or a csv source");
    }
    static IllegalArgumentException error(String s) { return new IllegalArgumentException(s); }
    static boolean absent(Object v) { return v == UNKNOWN || v == NOTHING; }
    static boolean nonempty(Object v) { return v instanceof String s && !s.isEmpty(); }
    static boolean numeric(Object v) { return v instanceof GbNumber || v instanceof Number; }
    static GbNumber number(Object v) {
        if (v instanceof GbNumber n) return n;
        if (v instanceof Float || v instanceof Double) return GbNumber.inexact(((Number) v).doubleValue());
        if (v instanceof Number n) return GbNumber.integer(n.longValue());
        throw error("expected a number, got " + kind(v));
    }
    static double dbl(Object v) { return number(v).doubleValue(); }
    static boolean eqNum(Object v, long n) { return numeric(v) && number(v).compare(GbNumber.integer(n)) == GbNumber.Order.EQUAL; }
    static boolean eqCondition(Object a, Object b) {
        if (a == UNKNOWN || b == UNKNOWN) throw error("unknown cannot be used as a condition");
        if (a == NOTHING || b == NOTHING) return a == b;
        return Boolean.TRUE.equals(math("=", a, b));
    }
    static String kind(Object v) {
        if (v instanceof Llm.ToolFunction) return "function";
        return RulesData.type(v);
    }
    static String str(Object v) {
        if (v instanceof Llm.ToolFunction fn) return "<function " + fn.replayName() + ">";
        return RulesData.str(v);
    }
    static Object math(String op, Object a, Object b) {
        if (op.equals("+") && (a instanceof String || b instanceof String)) return str(a) + str(b);
        if (a == UNKNOWN || b == UNKNOWN) return UNKNOWN;
        return RulesHost.binary(op, a, b, RulesHost::warn);
    }
    static String trim(String s) {
        int a = 0, b = s.length();
        while (a < b && white(s.charAt(a))) a++;
        while (b > a && white(s.charAt(b - 1))) b--;
        return s.substring(a, b);
    }
    private static boolean white(char c) { return c == ' ' || c >= '\t' && c <= '\r'; }
    static int length(String s) { return s.codePointCount(0, s.length()); }
    static String left(String s, int n) { return s.substring(0, s.offsetByCodePoints(0, Math.min(length(s), n))); }
    static Object decode(Object v) {
        if (!(v instanceof String s)) throw error("decode expects a string");
        try {
            return PersistJson.decode(s.getBytes(StandardCharsets.UTF_8));
        } catch (PersistJson.Malformed e) {
            throw error("decode error: " + e.getMessage().replaceFirst(" \\(line \\d+, column \\d+\\)$", ""));
        }
    }

    static String encode(Object v) {
        try {
            return PersistJson.encode(v);
        } catch (PersistJson.Unencodable e) {
            if (containsUnknown(v)) throw error("json_encode: " + "\u0060unknown\u0060"
                    + " has no JSON representation; omit the field or replace it with nothing (null)");
            throw error("json_encode: value is not JSON-encodable");
        }
    }
    private static boolean containsUnknown(Object v) {
        if (v instanceof List<?> a) return a.stream().anyMatch(LlmValues::containsUnknown);
        if (v instanceof Map<?, ?> m) return m.values().stream().anyMatch(LlmValues::containsUnknown);
        return v == UNKNOWN;
    }
    static Object parseOrUnknown(Object v) {
        if (!(v instanceof String s)) return UNKNOWN;
        s = trim(s);
        String fence = "\u0060\u0060\u0060";
        if (s.startsWith(fence)) {
            int line = s.indexOf('\n');
            if (line >= 0) s = s.substring(line + 1);
            int end = s.indexOf(fence);
            if (end >= 0) s = s.substring(0, end);
        }
        s = trim(s);
        return jsonValid(s) ? decode(s) : UNKNOWN;
    }

    static boolean jsonValid(String s) {
        return new Scanner(s).valid();
    }

    private static final class Scanner {
        private final String s;
        private int pos;
        private final ArrayDeque<Character> nesting = new ArrayDeque<>();
        Scanner(String s) { this.s = s; }
        private char peek() { return pos == s.length() ? '\0' : s.charAt(pos); }
        private boolean take(char c) {
            if (peek() != c) return false;
            pos++;
            return true;
        }
        private void space() {
            while (" \r\n\t".indexOf(peek()) >= 0) pos++;
        }
        private boolean quoted() {
            if (!take('"')) return false;
            while (pos < s.length()) {
                char c = s.charAt(pos++);
                if (c == '"') return true;
                if (c != '\\') continue;
                if (take('u')) {
                    for (int i = 0; i < 4; i++) {
                        if ("0123456789abcdefABCDEF".indexOf(peek()) < 0) return false;
                        pos++;
                    }
                } else {
                    if ("\"\\/bfnrt".indexOf(peek()) < 0) return false;
                    pos++;
                }
            }
            return false;
        }
        private boolean key() {
            space();
            if (!quoted()) return false;
            space();
            return take(':');
        }
        private boolean atom() {
            if (peek() == '"') return quoted();
            for (String word : List.of("true", "false", "null")) {
                if (s.startsWith(word, pos)) {
                    pos += word.length();
                    return true;
                }
            }
            var n = JSON_NUMBER.matcher(s).region(pos, s.length());
            if (!n.lookingAt()) return false;
            pos = n.end();
            return true;
        }
        boolean valid() {
            while (true) {
                space();
                if (peek() == '[' || peek() == '{') {
                    char close = s.charAt(pos++) == '[' ? ']' : '}';
                    space();
                    if (!take(close)) {
                        nesting.push(close);
                        if (close == '}' && !key()) return false;
                        continue;
                    }
                } else if (!atom()) return false;
                while (true) {
                    space();
                    if (nesting.isEmpty()) return pos == s.length();
                    char close = nesting.peek();
                    if (take(close)) nesting.pop();
                    else if (take(',')) {
                        if (close == '}' && !key()) return false;
                        break;
                    } else return false;
                }
            }
        }
    }

    static Object dropUnknown(Object v) {
        if (v instanceof Map<?, ?> m) {
            var out = row();
            m.forEach((k, item) -> { if (item != UNKNOWN) out.put((String) k, dropUnknown(item)); });
            return out;
        }
        if (v instanceof List<?> list) return list.stream().map(LlmValues::dropUnknown).toList();
        return v;
    }
}
