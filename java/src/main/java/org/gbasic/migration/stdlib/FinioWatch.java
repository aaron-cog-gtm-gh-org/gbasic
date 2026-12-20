package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbCalendar;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.Money;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class FinioWatch {
    private static final String SOURCE = "stdlib/finio_watch.bas";
    private static final List<String> SOURCE_KINDS = List.of("version_catalogue", "document", "changelog", "registry_page");
    private static final List<String> FINDING_KINDS = List.of("first_sight", "unchanged", "changed", "unreachable");
    private static final List<String> OBSERVATION_KINDS = List.of("unknown_code", "unknown_field", "unexpected_length",
            "unparsed_region", "contradictory_context");
    private static final BigDecimal TRUE_MIN = BigDecimal.ONE.subtract(BigDecimal.ONE.divide(BigDecimal.valueOf(2).pow(54)));
    private static final BigDecimal TRUE_MAX = BigDecimal.ONE.add(BigDecimal.ONE.divide(BigDecimal.valueOf(2).pow(53)));

    private FinioWatch() {}

    public static List<String> sourceKinds() { return SOURCE_KINDS; }
    public static List<String> findingKinds() { return FINDING_KINDS; }
    public static List<String> observationKinds() { return OBSERVATION_KINDS; }
    public static int maxDetailBytes() { return 64; }

    public static Map<String, Object> source(Object kind, Object detail) {
        if (SOURCE_KINDS.stream().noneMatch(value -> sameLocation(value, kind))) {
            throw userError(43, 9, "finio_watch.source: '" + text(kind) + "' is not one of " + String.join(", ", SOURCE_KINDS));
        }
        var opts = options(detail, "finio_watch.source(" + kind + ")", "reference", "watching", "last_seen", "last_checked");
        Object reference = required(opts, "reference", "finio_watch.source");
        Object watching = required(opts, "watching", "finio_watch.source");
        var out = GbValues.record("kind", kind, "reference", reference, "watching", watching);
        for (String key : List.of("last_seen", "last_checked")) {
            if (opts.containsKey(key)) out.put(key, opts.get(key));
        }
        return copyRecord(out);
    }

    public static Map<String, Object> check(Map<String, ?> src, Object observed, Object today) {
        return check((Object) src, observed, today);
    }

    public static Map<String, Object> check(Object src, Object observed, Object today) {
        String label = "finio_watch.check observed";
        var opts = options(observed, label, "ok", "content", "message");
        Object ok = required(opts, "ok", label);
        condition(ok, 75, 5);
        if (!equal(ok, true, 75, 11)) {
            Object reference = field(src, "reference", 77, 32, 76, 9);
            return record("finding", "unreachable", "reference", reference, "watching", field(src, "watching", 78, 31, 76, 9),
                    "checked", today, "why", opts.containsKey("message") ? opts.get("message") : "the caller did not say why",
                    "means", "this watch is not working; it says nothing about whether " + text(reference) + " has moved");
        }
        String seen = fingerprint(required(opts, "content", label));
        if (!(src instanceof Map<?, ?> source)) throw runtimeError(85, 5, "has: first argument must be a record");
        if (!source.containsKey("last_seen")) {
            return record("finding", "first_sight", "reference", field(source, "reference", 86, 56),
                    "watching", field(source, "watching", 86, 81), "checked", today, "fingerprint", seen,
                    "means", "nothing was known about this source before; this is the baseline");
        }
        Object previous = field(source, "last_seen", 90, 11);
        condition(previous, 90, 5);
        if (equal(previous, seen, 90, 22)) {
            return record("finding", "unchanged", "reference", field(source, "reference", 91, 54),
                    "watching", field(source, "watching", 91, 79), "checked", today, "fingerprint", seen, "means", "");
        }
        Object reference = field(source, "reference", 94, 48);
        Object watching = field(source, "watching", 94, 73);
        return record("finding", "changed", "reference", reference, "watching", watching,
                "checked", today, "fingerprint", seen, "was", previous, "means", watching);
    }

    private static String fingerprint(Object content) {
        byte[] data;
        if (content instanceof Finio.Raw raw) data = raw.bytes();
        else if (content instanceof String string) data = bytes(string);
        else throw runtimeError(110, 5, "byte_count: argument must be a string");
        int state = 0x811c9dc5;
        for (byte item : data) {
            state = (state ^ Byte.toUnsignedInt(item)) * 16777619;
        }
        return data.length + ":" + HexFormat.of().toHexDigits(state);
    }

    public static Map<String, Object> observation(Object observation) {
        String label = "finio_watch.observation";
        var opts = options(observation, label, "adapter", "revision", "kind", "detail", "where", "seen");
        for (String field : List.of("adapter", "revision", "kind", "detail", "seen")) {
            required(opts, field, label);
        }
        Object kind = opts.get("kind");
        if (OBSERVATION_KINDS.stream().noneMatch(value -> sameLocation(value, kind))) {
            throw userError(160, 9, label + ": '" + text(kind) + "' is not one of " + String.join(", ", OBSERVATION_KINDS));
        }
        Object detail = opts.get("detail");
        int size = detail instanceof Finio.Raw raw ? raw.bytes().length : bytes(text(detail)).length;
        if (size > maxDetailBytes()) {
            throw userError(163, 9, label + ": the detail is " + size
                    + " bytes and an observation records a TOKEN, not content (limit " + maxDetailBytes()
                    + "). §9: observations record tokens and locations, never the content of a customer record.");
        }
        return copyRecord(opts);
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Map<String, Object>> observe(Map<String, ? extends Map<String, ?>> log, Object input) {
        return (Map<String, Map<String, Object>>) (Map<?, ?>) observe((Object) log, input);
    }

    public static Map<String, Object> observe(Object log, Object input) {
        return observe(log, input, System.err::println);
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Map<String, Object>> observe(Map<String, ? extends Map<String, ?>> log, Object input,
                                                            Consumer<String> warning) {
        var result = new LinkedHashMap<String, Map<String, Object>>();
        observe((Object) log, input, warning).forEach((key, row) -> result.put(key, copyRecord((Map<?, ?>) row)));
        return Collections.unmodifiableMap(result);
    }

    public static Map<String, Object> observe(Object log, Object input, Consumer<String> warning) {
        var o = observation(input);
        String key = text(o.get("adapter")) + "/" + text(o.get("revision")) + "/" + text(o.get("kind")) + "/" + text(o.get("detail"));
        boolean existing = GbOps.has(log, key, new GbOps.Site(SOURCE, 178, 5));
        var out = new LinkedHashMap<>(copyRecord((Map<?, ?>) log));
        Object seen = o.get("seen");
        if (existing) {
            Object item = out.get(key);
            Object occurrences = add(field(item, "occurrences", 180, 26, 180, 39), 1, 180, 39, warning);
            if (!(item instanceof Map<?, ?> map)) {
                throw new GbOps.Site(SOURCE, 180, 9).error(1003, "field assignment expects a record");
            }
            var row = new LinkedHashMap<>(copyRecord(map));
            row.put("occurrences", occurrences);
            Object last = field(row, "last_seen", 181, 22);
            if (ordered(seen, last, true, 181, 9, 19)) row.put("last_seen", seen);
            Object first = field(row, "first_seen", 184, 22);
            if (ordered(seen, first, false, 184, 9, 19)) row.put("first_seen", seen);
            if (o.containsKey("where")) {
                appendLocation(row, o.get("where"));
            }
            out.put(key, Collections.unmodifiableMap(row));
        } else {
            out.put(key, record("adapter", o.get("adapter"), "revision", o.get("revision"), "kind", o.get("kind"),
                    "detail", o.get("detail"), "first_seen", seen, "last_seen", seen, "occurrences", 1,
                    "where", o.containsKey("where") ? List.of(o.get("where")) : List.of()));
        }
        return Collections.unmodifiableMap(out);
    }

    public static List<Map<String, Object>> observationsFor(Map<String, ? extends Map<String, ?>> log, Object adapter) {
        return observationsFor(log, adapter, System.err::println);
    }

    public static List<Map<String, Object>> observationsFor(Map<String, ? extends Map<String, ?>> log, Object adapter,
                                                            Consumer<String> warning) {
        return observationsFor((Object) log, adapter, warning).stream()
                .map(row -> copyRecord((Map<?, ?>) row)).toList();
    }

    public static List<?> observationsFor(Object log, Object adapter) {
        return observationsFor(log, adapter, System.err::println);
    }

    private static List<?> observationsFor(Object log, Object adapter, Consumer<String> warning) {
        if (!(log instanceof Map<?, ?> entries)) throw runtimeError(210, 5, "keys: argument must be a record");
        var out = new ArrayList<>();
        for (var entry : entries.values()) {
            Object observed = field(entry, "adapter", 211, 18, 211, 27);
            condition(observed, 211, 9);
            condition(adapter, 211, 9);
            if (equal(observed, adapter, 211, 27, warning)) out.add(copyValue(entry));
        }
        return List.copyOf(out);
    }

    public static List<Map<String, Object>> due(List<? extends Map<String, ?>> entries, Object today) {
        return due((Object) entries, today);
    }

    private static List<Map<String, Object>> due(Object entries, Object today) {
        var out = new ArrayList<Map<String, Object>>();
        for (var entry : GbOps.iterable(entries, new GbOps.Site(SOURCE, 224, 5))) {
            Object priority = GbOps.has(entry, "maintenance_priority", new GbOps.Site(SOURCE, 226, 9))
                    ? field(entry, "maintenance_priority", 227, 21, 227, 13) : "periodic";
            condition(priority, 234, 9);
            if (equal(priority, "dormant", 234, 16)) continue;
            if (GbOps.has(entry, "next_review_due", new GbOps.Site(SOURCE, 235, 13))) {
                Object when = field(entry, "next_review_due", 236, 29, 236, 17);
                if (textOrder(text(when), text(today)) <= 0) {
                    out.add(record("id", field(entry, "id", 237, 40, 237, 21), "due", when, "priority", priority));
                }
            } else {
                out.add(record("id", field(entry, "id", 240, 36, 240, 17), "due", UNKNOWN, "priority", priority,
                        "why", "no next_review_due has ever been set"));
            }
        }
        return List.copyOf(out);
    }

    public static List<Map<String, Object>> reviewQueue(List<? extends Map<String, ?>> entries,
                                                         Map<String, ? extends Map<String, ?>> log, Object today) {
        return reviewQueue((Object) entries, log, today);
    }

    public static List<Map<String, Object>> reviewQueue(Object entries, Object log, Object today) {
        return reviewQueue(entries, log, today, System.err::println);
    }

    public static List<Map<String, Object>> reviewQueue(Object entries, Object log, Object today,
                                                         Consumer<String> warning) {
        var out = new ArrayList<Map<String, Object>>();
        for (var row : due(entries, today)) {
            var observations = observationsFor(log, row.get("id"), warning);
            Object total = 0;
            for (var item : observations) {
                total = add(total, field(item, "occurrences", 259, 30, 259, 13), 259, 27, warning);
            }
            String why = "review is due";
            int rank = 1;
            if (ordered(total, 0, true, 263, 9, 18)) {
                why += ", and " + observations.size() + " kind(s) of thing this adapter could not explain have been seen "
                        + text(total) + " time(s)";
                rank = 2 + observations.size();
            }
            out.add(review(row.get("id"), row.get("due"), row.get("priority"), observations.size(), total, rank, why));
        }
        for (var item : GbOps.recordValues(log, new GbOps.Site(SOURCE, 275, 5))) {
            boolean already = false;
            for (var row : out) {
                Object adapter = field(item, "adapter", 279, 24, 279, 21);
                condition(row.get("id"), 279, 13);
                condition(adapter, 279, 13);
                if (equal(row.get("id"), adapter, 279, 21, warning)) already = true;
            }
            if (!already) {
                Object adapter = field(item, "adapter", 284, 32, 284, 13);
                Object occurrences = field(item, "occurrences", 285, 63, 284, 13);
                Object rank = add(2, occurrences, 286, 35, warning);
                out.add(review(adapter, UNKNOWN, "unscheduled", 1, occurrences, rank,
                        "not due, but production has produced " + text(occurrences)
                                + " thing(s) this adapter could not explain -- which is the case §13 calls interesting"));
            }
        }
        return rankDescending(out);
    }

    private static List<Map<String, Object>> rankDescending(List<Map<String, Object>> items) {
        var out = new ArrayList<Map<String, Object>>();
        boolean[] taken = new boolean[items.size()];
        for (int i = 0; i < items.size(); i++) {
            int best = -1;
            for (int j = 0; j < items.size(); j++) {
                if (!taken[j] && (best < 0 || ordered(items.get(j).get("rank"), items.get(best).get("rank"), true,
                        313, 17, 46))) best = j;
            }
            taken[best] = true;
            out.add(items.get(best));
        }
        return List.copyOf(out);
    }

    private static Map<String, Object> review(Object id, Object due, Object priority, int kinds,
                                               Object occurrences, Object rank, String why) {
        return record("id", id, "due", due, "priority", priority, "observation_kinds", kinds,
                "occurrences", occurrences, "rank", rank, "why", why);
    }

    private static Map<?, ?> options(Object input, String label, String... known) {
        if (!(input instanceof Map<?, ?> opts)) throw userError(330, 9, label + " expects a record");
        var allowed = List.of(known);
        for (Object key : opts.keySet()) {
            if (!allowed.contains(key)) {
                throw userError(334, 13, label + ": unknown field '" + key + "' (known: " + String.join(", ", allowed) + ")");
            }
        }
        return opts;
    }

    private static Object required(Map<?, ?> map, String key, String label) {
        if (!map.containsKey(key)) throw userError(342, 9, label + " requires '" + key + "'");
        return map.get(key);
    }

    private static Object field(Map<?, ?> map, String key, int line, int column) {
        return field(map, key, line, column, line, column);
    }

    private static Object field(Object record, String key, int line, int column, int statementLine, int statementColumn) {
        try {
            return GbOps.field(record, key, new GbOps.Site(SOURCE, line, column),
                    new GbOps.Site(SOURCE, statementLine, statementColumn));
        } catch (GbRuntimeException error) {
            throw runtimeError(error.line(), error.column(), error.getMessage());
        }
    }

    private static Object field(Object value, String key, int line, int column, int statementColumn) {
        return field(value, key, line, column, line, statementColumn);
    }

    private static Map<String, Object> record(Object... fields) {
        return copyRecord(GbValues.record(fields));
    }

    private static Map<String, Object> copyRecord(Map<?, ?> map) {
        var out = new LinkedHashMap<String, Object>();
        map.forEach((key, value) -> out.put((String) key, copyValue(value)));
        return Collections.unmodifiableMap(out);
    }

    private static Object copyValue(Object value) {
        if (value instanceof Map<?, ?> map) return copyRecord(map);
        if (value instanceof List<?> list) return list.stream().map(FinioWatch::copyValue).toList();
        return value;
    }

    private static byte[] bytes(String value) { return value.getBytes(StandardCharsets.UTF_8); }
    private static String text(Object value) { return value instanceof Finio.Raw raw ? raw.toString() : GbPrint.format(value); }
    private static int textOrder(String a, String b) { return Arrays.compareUnsigned(bytes(a), bytes(b)); }

    private static void appendLocation(Map<String, Object> row, Object where) {
        Object saved = field(row, "where", 190, 39);
        if (saved instanceof List<?> locations) {
            if (locations.size() < 5 && locations.stream().noneMatch(old -> sameLocation(old, where))) {
                var copy = new ArrayList<Object>(locations);
                copy.add(copyValue(where));
                row.put("where", List.copyOf(copy));
            }
        } else if (saved instanceof String value) {
            int nul = value.indexOf(0);
            if (bytes(nul < 0 ? value : value.substring(0, nul)).length >= 5) return;
            if (!(where instanceof String needle)) {
                throw runtimeError(191, 16, "contains: searching a string expects a string or regex needle, not " + type(where));
            }
            if (!value.contains(needle)) {
                throw runtimeError(192, 17, "append expects an array, or a file reference to add text to a file; "
                        + "it does not take a string as a path, so write {file}path");
            }
        } else if (saved instanceof Map<?, ?> map) {
            if (map.size() < 5) throw runtimeError(191, 13, "contains expects an array or a string");
        } else {
            throw runtimeError(190, 47, "count: argument must be a string, array, or record");
        }
    }

    private static boolean equal(Object a, Object b, int line, int column) {
        return equal(a, b, line, column, System.err::println);
    }

    private static boolean equal(Object a, Object b, int line, int column, Consumer<String> warning) {
        if ((a instanceof GbDateTime) != (b instanceof GbDateTime)) throw runtimeError(line, column, "date/time comparison requires date/time values");
        if (a instanceof GbDuration || b instanceof GbDuration) return sameLocation(a, b);
        if ((a instanceof Money) != (b instanceof Money)) throw runtimeError(line, column, "money comparison requires money values");
        Object numeric = a instanceof String ? b : a;
        Object string = a instanceof String ? a : b;
        if (string instanceof String value && number(numeric) != null && readsAsNumber(value)) {
            warning.accept("warning: the number " + text(numeric) + " and the text \""
                    + value.substring(0, Math.min(40, value.length()))
                    + "\" are not equal, since text is never a number; convert one side with number() or {number}"
                    + " to compare them as numbers at " + SOURCE + ":" + line + ":" + column + " [2122]");
        }
        GbNumber x = number(a), y = number(b);
        return x != null && y != null ? GbValues.numEquals(x, y) : sameLocation(a, b);
    }

    private static boolean readsAsNumber(String text) {
        try {
            GbValues.number(text);
            return true;
        } catch (GbError error) {
            return false;
        }
    }

    private static boolean sameLocation(Object a, Object b) {
        if (a instanceof Boolean bool && number(b) != null) return numericBoolean(number(b), bool);
        if (b instanceof Boolean bool && number(a) != null) return numericBoolean(number(a), bool);
        if (a instanceof GbDateTime x && b instanceof GbDateTime y) return GbCalendar.compare(x, y) == 0;
        if (a instanceof GbDuration x && b instanceof GbDuration y) {
            return x.calendarMonths() == y.calendarMonths() && seconds(x) == seconds(y);
        }
        return storageEqual(a, b);
    }

    private static boolean storageEqual(Object a, Object b) {
        GbNumber x = number(a), y = number(b);
        if (x != null && y != null) return GbValues.numEquals(x, y) || isNaN(x) && isNaN(y);
        if (isText(a) && isText(b)) return Arrays.equals(stringBytes(a), stringBytes(b));
        if (a instanceof List<?> left && b instanceof List<?> right) {
            if (left.size() != right.size()) return false;
            for (int i = 0; i < left.size(); i++) if (!storageEqual(left.get(i), right.get(i))) return false;
            return true;
        }
        if (a instanceof Map<?, ?> left && b instanceof Map<?, ?> right) {
            return left.keySet().equals(right.keySet()) && left.keySet().stream().allMatch(key -> storageEqual(left.get(key), right.get(key)));
        }
        return Objects.equals(a, b);
    }

    private static boolean isNaN(GbNumber value) {
        return value.compare(value) == GbNumber.Order.UNORDERED;
    }

    private static boolean isText(Object value) {
        return value instanceof String || value instanceof Finio.Raw;
    }

    private static byte[] stringBytes(Object value) {
        return value instanceof Finio.Raw raw ? raw.bytes() : bytes((String) value);
    }

    private static String type(Object value) {
        return isText(value) ? "string" : Frame.type(value);
    }

    private static long seconds(GbDuration value) {
        return 604800L * value.weeks() + 86400L * value.days() + 3600L * value.hours()
                + 60L * value.minutes() + value.seconds();
    }

    private static boolean numericBoolean(GbNumber value, boolean bool) {
        if (value.kind() == GbNumber.Kind.INEXACT) return GbValues.numEquals(value, GbNumber.integer(bool ? 1 : 0));
        BigDecimal exact = value.exactValue();
        // Native compares the number's binary64 value to a boolean; use the exact rounding interval.
        return bool ? exact.compareTo(TRUE_MIN) >= 0 && exact.compareTo(TRUE_MAX) <= 0 : exact.signum() == 0;
    }

    private static boolean ordered(Object a, Object b, boolean greater, int line, int column, int operator) {
        condition(a, line, column);
        condition(b, line, column);
        int order;
        if (isText(a) && isText(b)) order = Arrays.compareUnsigned(stringBytes(a), stringBytes(b));
        else if (a instanceof GbDateTime x && b instanceof GbDateTime y) order = GbCalendar.compare(x, y);
        else if (a instanceof GbDuration x && b instanceof GbDuration y) {
            if (x.calendarMonths() != 0 || y.calendarMonths() != 0) {
                throw runtimeError(line, operator, "a month has no fixed length; compare exact durations or use dates.between");
            }
            order = Long.compare(seconds(x), seconds(y));
        }
        else if (a instanceof Money x && b instanceof Money y) {
            try {
                order = x.compareTo(y);
            } catch (IllegalArgumentException error) {
                throw runtimeError(line, operator, error.getMessage());
            }
        } else {
            GbNumber x = a instanceof Boolean bool ? GbNumber.integer(bool ? 1 : 0) : number(a);
            GbNumber y = b instanceof Boolean bool ? GbNumber.integer(bool ? 1 : 0) : number(b);
            if (x == null || y == null) {
                if (a instanceof GbDateTime || b instanceof GbDateTime) {
                    throw runtimeError(line, operator, "date/time comparison requires date/time values");
                }
                if (a instanceof GbDuration || b instanceof GbDuration) {
                    throw runtimeError(line, operator, "duration comparison requires duration values");
                }
                if (a instanceof Money || b instanceof Money) {
                    throw runtimeError(line, operator, "money comparison requires money values");
                }
                if (a instanceof List<?> || b instanceof List<?>) throw runtimeError(line, operator, "arrays support only = and !=");
                if (a instanceof Map<?, ?> || b instanceof Map<?, ?>) throw runtimeError(line, operator, "records support only = and !=");
                if (a == NOTHING || b == NOTHING) throw runtimeError(line, operator, "unknown and nothing support only = and !=");
                if (isText(a) || isText(b)) {
                    throw runtimeError(line, operator, "a string and a " + type(isText(a) ? b : a)
                            + " have no order; = and != answer, the ordering operators do not");
                }
                throw runtimeError(line, operator, "values do not support ordering");
            }
            GbNumber.Order compared = x.compare(y);
            return greater ? compared == GbNumber.Order.GREATER : compared == GbNumber.Order.LESS;
        }
        return greater ? order > 0 : order < 0;
    }

    private static GbNumber number(Object value) {
        if (value instanceof GbNumber number) return number;
        if (value instanceof Integer integer) return GbNumber.integer(integer);
        if (value instanceof Long integer) return GbNumber.integer(integer);
        if (value instanceof BigDecimal decimal) return GbNumber.parse(decimal.toPlainString());
        return null;
    }

    private static Object add(Object a, Object b, int line, int column, Consumer<String> warning) {
        if (isText(a) || isText(b)) return text(a) + text(b);
        if (a == UNKNOWN || b == UNKNOWN) return UNKNOWN;
        GbNumber x = number(a), y = number(b);
        if (x == null || y == null) {
            if (a instanceof Money || b instanceof Money) {
                Money money = a instanceof Money value ? value : (Money) b;
                throw runtimeError(line, column, "cannot use '+' between money and a plain number; money needs a currency -- write {"
                        + money.currency().code() + "}\"0.00\" rather than 0");
            }
            throw runtimeError(line, column, "arithmetic operator '+' expected number but got " + type(x == null ? a : b));
        }
        return x.calculate(GbNumber.Operator.ADD, y, code -> {
            String kind = x.kind() == GbNumber.Kind.INTEGER && y.kind() == GbNumber.Kind.INTEGER ? "integers" : "numbers";
            warning.accept("warning: this sum of two exact " + kind + " does not fit a whole number the runtime can hold, "
                    + "so the answer is approximate from here on at " + SOURCE + ":" + line + ":" + column + " [" + code + "]");
        });
    }

    private static void condition(Object value, int line, int column) {
        if (value == UNKNOWN) throw runtimeError(line, column, "unknown cannot be used as a condition");
    }

    private static GbError userError(int line, int column, String message) {
        return new GbError(message, 2000, SOURCE, line, column);
    }

    private static GbError runtimeError(int line, int column, String message) {
        return new GbError(message, 1003, SOURCE, line, column);
    }
}
