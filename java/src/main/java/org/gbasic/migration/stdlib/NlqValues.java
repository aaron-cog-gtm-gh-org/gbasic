package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbNumber.Order;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

final class NlqValues {
    static final Comparator<String> TEXT_ORDER = (a, b) -> {
        int i = 0;
        while (i < a.length() && i < b.length()) {
            int x = a.codePointAt(i), y = b.codePointAt(i);
            if (x != y) return Integer.compare(x, y);
            i += Character.charCount(x);
        }
        return Integer.compare(a.length(), b.length());
    };

    private NlqValues() {}

    static IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message);
    }

    static Map<String, Object> rec(Object... members) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < members.length; i += 2) result.put((String) members[i], members[i + 1]);
        return result;
    }

    static Object copy(Object value) {
        if (value instanceof Map<?, ?> record) {
            Map<String, Object> result = new LinkedHashMap<>();
            record.forEach((key, item) -> result.put((String) key, copy(item)));
            return Collections.unmodifiableMap(result);
        }
        if (value instanceof List<?> array) return array.stream().map(NlqValues::copy).toList();
        return value;
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> output(Map<String, ?> value) {
        return (Map<String, Object>) copy(value);
    }

    static Map<?, ?> record(Object value, String message) {
        if (value instanceof Map<?, ?> fields) return fields;
        throw error(message);
    }

    static Object field(Object record, String name) {
        var fields = record(record, "field access expects a record");
        if (!fields.containsKey(name)) throw error("unknown record field: " + name);
        return fields.get(name);
    }

    static Object bracket(Object item, String name) {
        var fields = record(item, "indexing expected array or record but got " + type(item));
        return fields.containsKey(name) ? fields.get(name) : UNKNOWN;
    }

    static String recordKey(Object key) {
        if (key instanceof String text) return text;
        throw error("indexing a record expected string but got " + type(key));
    }

    static boolean has(Object record, String name) {
        return record(record, "has: first argument must be a record").containsKey(name);
    }

    static List<String> keys(Object record) {
        return record(record, "keys: argument must be a record").keySet().stream().map(String.class::cast).toList();
    }

    static List<?> array(Object value) {
        if (value instanceof List<?> list) return list;
        throw error("for in expects an array, a file, an sql block or a csv source");
    }

    static Object index(List<?> array, int at) {
        if (at < 0 || at >= array.size()) throw error("array index out of range");
        return array.get(at);
    }

    static Object index(Object value, int at) {
        if (value instanceof List<?> list) return index(list, at);
        if (value instanceof Map<?, ?>) throw error("indexing a record expected string but got number");
        if (value instanceof String) throw error("indexing expected array or record but got string; use mid for part of a string");
        throw error("indexing expected array or record but got " + type(value));
    }

    static Object fallback(Map<?, ?> options, String name, Object value) {
        return options.containsKey(name) ? options.get(name) : value;
    }

    static Map<String, Object> options(Object value, List<String> known, String label) {
        if (value == UNKNOWN || value == NOTHING) return new LinkedHashMap<>();
        var record = record(value, label + " expects an options record");
        Map<String, Object> result = new LinkedHashMap<>();
        record.forEach((key, item) -> {
            if (!known.contains(key)) {
                throw error(label + ": unknown option '" + key + "' (known: " + String.join(", ", known) + ")");
            }
            result.put((String) key, item);
        });
        return result;
    }

    static String string(Object value) {
        if (value instanceof Float f) return GbPrint.formatDouble(f.doubleValue());
        if (value instanceof Short || value instanceof Byte) return value.toString();
        return GbPrint.format(value);
    }

    static String lower(Object value) {
        if (!(value instanceof String text)) throw error("lower expects a string");
        return text.toLowerCase(Locale.ROOT);
    }

    static String join(Object value, String separator) {
        if (!(value instanceof List<?> items)) throw error("join expects an array");
        StringJoiner result = new StringJoiner(separator);
        for (int i = 0; i < items.size(); i++) {
            Object item = items.get(i);
            if (item == NOTHING || item == UNKNOWN) {
                throw error("join's element " + i + " is " + item
                        + ", which has no text; give a missing value one first, as in default(x, \"\")");
            }
            if (item instanceof List<?> || item instanceof Map<?, ?>) {
                String kind = item instanceof List<?> ? "an array" : "a record";
                throw error("join's element " + i + " is " + kind
                        + "; join takes text and simple values (a number, a date, money, a duration, true or false), "
                        + "so turn it into text first");
            }
            result.add(string(item));
        }
        return result.toString();
    }

    static int length(String text) {
        return text.codePointCount(0, text.length());
    }

    static int count(Object value) {
        if (value instanceof List<?> items) return items.size();
        if (value instanceof Map<?, ?> fields) return fields.size();
        if (value instanceof String text) {
            int end = text.indexOf('\0');
            return (end < 0 ? text : text.substring(0, end)).getBytes(StandardCharsets.UTF_8).length;
        }
        throw error("count: argument must be a string, array, or record");
    }

    static boolean truth(Object value) {
        if (value == UNKNOWN) throw error("unknown cannot be used as a condition");
        if (value == NOTHING) return false;
        if (value instanceof Boolean b) return b;
        if (value instanceof String s) return !s.isEmpty() && s.charAt(0) != '\0';
        if (value instanceof Map<?, ?> m) return !m.isEmpty();
        if (value instanceof List<?> l) return !l.isEmpty();
        if (value instanceof Money m) return m.units() != 0;
        if (value instanceof GbDuration d) return d.years() != 0 || d.months() != 0 || d.weeks() != 0 || d.days() != 0
                || d.hours() != 0 || d.minutes() != 0 || d.seconds() != 0;
        if (value instanceof GbNumber || value instanceof Number) return numeric(value) != 0;
        return true;
    }

    static double numeric(Object value) {
        if (value instanceof GbNumber number) return number.doubleValue();
        if (value instanceof Number number) return number.doubleValue();
        if (value instanceof Boolean flag) return flag ? 1 : 0;
        throw error("arithmetic expects numbers");
    }

    static Order compareCount(long count, Object value) {
        if (value == UNKNOWN) throw error("unknown cannot be used as a condition");
        if (value instanceof String) {
            throw error("a string and a number have no order; = and != answer, the ordering operators do not");
        }
        if (value == NOTHING) throw error("unknown and nothing support only = and !=");
        if (value instanceof List<?>) throw error("arrays support only = and !=");
        if (value instanceof Map<?, ?>) throw error("records support only = and !=");
        if (value instanceof Money) throw error("money comparison requires money values");
        if (value instanceof GbDateTime) throw error("date/time comparison requires date/time values");
        if (value instanceof GbDuration) throw error("duration comparison requires duration values");
        return GbNumber.integer(count).compare(value instanceof Boolean flag
                ? GbNumber.integer(flag ? 1 : 0) : number(value));
    }

    static double arithmeticNumber(Object value, String operator) {
        return checkedNumber(value, operator).doubleValue();
    }

    static GbNumber checkedNumber(Object value, String operator) {
        if (!(value instanceof GbNumber || value instanceof Number)) {
            throw error("arithmetic operator '" + operator + "' expected number but got " + type(value));
        }
        return number(value);
    }

    private static GbNumber number(Object value) {
        if (value instanceof GbNumber number) return number;
        if (value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long) {
            return GbNumber.integer(((Number) value).longValue());
        }
        return GbNumber.inexact(numeric(value));
    }

    private static String type(Object value) {
        if (value == NOTHING || value == UNKNOWN) return value.toString();
        if (value instanceof Boolean) return "boolean";
        if (value instanceof Map<?, ?>) return "record";
        if (value instanceof List<?>) return "array";
        if (value instanceof String) return "string";
        if (value instanceof GbNumber || value instanceof Number) return "number";
        if (value instanceof Money) return "money";
        if (value instanceof GbDateTime) return "datetime";
        if (value instanceof GbDuration) return "duration";
        return value == null ? "null" : value.getClass().getSimpleName();
    }

    static <T> void appendUnique(List<T> list, T item) {
        if (!list.contains(item)) list.add(item);
    }

    static List<String> splitId(String id) {
        return List.of(id.split("\\.", -1));
    }

    static String prefix(List<String> parts) {
        return String.join(".", parts.subList(0, parts.size() - 1));
    }

    static String bare(String id) {
        return id.substring(id.lastIndexOf('.') + 1);
    }

    static String id(Object row) {
        return string(tableId(row));
    }

    static Object tableId(Object row) {
        String schema = string(field(row, "schema"));
        Object name = field(row, "table");
        return schema.isEmpty() ? name : schema + "." + string(name);
    }

    static List<String> sorted(List<String> values) {
        List<String> result = new ArrayList<>(values);
        result.sort(TEXT_ORDER);
        return result;
    }
}
