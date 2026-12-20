package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

import java.util.AbstractMap;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

final class RulesData {
    private RulesData() {}

    private static final class Snapshot extends AbstractMap<String, Object> {
        private final Map<String, Object> fields;

        Snapshot(Map<String, Object> fields) {
            this.fields = Collections.unmodifiableMap(fields);
        }

        @Override public Set<Entry<String, Object>> entrySet() { return fields.entrySet(); }
        @Override public Object get(Object key) { return fields.get(key); }
        @Override public boolean containsKey(Object key) { return fields.containsKey(key); }
    }

    static Object copy(Object value) {
        if (value instanceof Snapshot) return value;
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> fields = new LinkedHashMap<>();
            map.forEach((key, item) -> fields.put((String) key, copy(item)));
            return new Snapshot(fields);
        }
        if (value instanceof List<?> list) return list.stream().map(RulesData::copy).toList();
        return value;
    }

    static Map<String, Object> rec(Object... pairs) {
        Map<String, Object> fields = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) fields.put((String) pairs[i], copy(pairs[i + 1]));
        return new Snapshot(fields);
    }

    static IllegalArgumentException error(String message) { return new IllegalArgumentException(message); }
    static boolean absent(Object v) { return v == UNKNOWN || v == NOTHING; }
    static boolean has(Object v, String key) { return v instanceof Map<?, ?> m && m.containsKey(key); }

    static Object lookup(Object value, String key) {
        if (!(value instanceof Map<?, ?> m)) throw error("indexing expected array or record but got " + type(value));
        return m.containsKey(key) ? m.get(key) : UNKNOWN;
    }

    static Object field(Object value, String key) {
        if (!(value instanceof Map<?, ?> m)) throw error("field access expects a record");
        if (!m.containsKey(key)) throw error("unknown record field: " + key);
        return m.get(key);
    }

    static String key(Object value) {
        if (value instanceof String s) return s;
        throw error("indexing a record expected string but got " + type(value));
    }

    static List<?> list(Object value) {
        if (value instanceof List<?> a) return a;
        throw error("for in expects an array, a file, an sql block or a csv source");
    }

    static List<String> keys(Object value) {
        if (value instanceof Map<?, ?> m) return m.keySet().stream().map(RulesData::key).toList();
        throw error("keys: argument must be a record");
    }

    static Object at(List<?> items, int i) {
        if (i >= items.size()) throw error("array index out of range");
        return items.get(i);
    }

    static String type(Object v) {
        if (absent(v)) return v.toString();
        if (v instanceof Boolean) return "boolean";
        if (v instanceof String) return "string";
        if (v instanceof GbNumber || v instanceof Number) return "number";
        if (v instanceof Money) return "money";
        if (v instanceof GbDateTime) return "datetime";
        if (v instanceof GbDuration) return "duration";
        if (v instanceof Map<?, ?>) return "record";
        if (v instanceof List<?>) return "array";
        if (v instanceof Function<?, ?> || v instanceof Supplier<?> || v instanceof Runnable) return "function";
        return v == null ? "null" : v.getClass().getSimpleName();
    }

    static String str(Object v) {
        if (type(v).equals("function")) return "<function>";
        if (v instanceof Float f) return GbPrint.formatDouble(f.doubleValue());
        if (v instanceof Short || v instanceof Byte) return v.toString();
        return GbPrint.format(v);
    }

    static boolean truth(Object value) {
        if (value == UNKNOWN) throw error("unknown cannot be used as a condition");
        if (value == NOTHING) return false;
        if (value instanceof Boolean b) return b;
        if (value instanceof String s) return !s.isEmpty() && s.charAt(0) != 0;
        if (value instanceof List<?> a) return !a.isEmpty();
        if (value instanceof Map<?, ?> m) return !m.isEmpty();
        if (value instanceof Money m) return m.units() != 0;
        if (value instanceof GbDuration d) return !d.equals(new GbDuration(0, 0, 0, 0, 0, 0, 0));
        if (value instanceof Number n) return n.doubleValue() != 0;
        if (value instanceof GbNumber n) return n.doubleValue() != 0;
        return true;
    }

    static String kind(Object e) { return str(field(e, "kind")); }
    static boolean isKind(Object e, String k) { return has(e, "kind") && k.equals(field(e, "kind")); }
}
