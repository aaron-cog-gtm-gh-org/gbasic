package org.gbasic.migration.stdlib;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Automation {
    private record Gate(boolean allowed, String needs, String reason) {}

    private Automation() {}

    private static Gate gate(Object decision, Object context, Object rehearsal) {
        if (!(decision instanceof Map<?, ?>) || field(decision, "recommendation") == UNKNOWN) {
            throw error(30, 13, "automation: expected a Decision");
        }
        try {
            Reasoning.checkContext(context, "automation");
        } catch (IllegalArgumentException failure) {
            throw new GbRuntimeException(2000, failure.getMessage(), "stdlib/reasoning.bas",
                    context instanceof Map<?, ?> ? 212 : 207, context instanceof Map<?, ?> ? 17 : 13);
        }
        Object authority = field(context, "authority");
        if (authority == UNKNOWN) {
            throw error(35, 13, "automation: the context needs an authority -- unset means NOTHING may execute,"
                    + " and leaving it out must not quietly mean the opposite");
        }
        Object need = field(authority, "min_rehearsal_periods", 44, 20);
        if (need == UNKNOWN) {
            throw error(46, 13, "automation: authority must declare min_rehearsal_periods -- how much history"
                    + " this process must be replayed against before it may act (design R5)");
        }
        if (rehearsal == UNKNOWN) {
            return new Gate(false, "rehearsal", "this process has never been replayed against history,"
                    + " so nothing is known about how often it fires or how often it is wrong (design R5)");
        }
        Object periods = field(rehearsal, "periods", 56, 21);
        if (ordered(periods, need, 56, 33) == GbNumber.Order.LESS) {
            return new Gate(false, "rehearsal", "rehearsed over " + GbPrint.format(periods)
                    + " periods, which is short of the " + GbPrint.format(need) + " this authority requires");
        }

        Object required = field(decision, "authority_required");
        if (required == UNKNOWN) throw runtimeError(64, 9, "unknown cannot be used as a condition");
        if (Boolean.TRUE.equals(required) || required instanceof GbNumber n && n.compare(num(1)) == GbNumber.Order.EQUAL) {
            Object approval = field(context, "approval");
            if (approval == UNKNOWN || field(approval, "by", 66, 47) == UNKNOWN) {
                return new Gate(false, "approval", "this recommendation exceeds the delegated"
                        + " authority and no approval is on file: " + GbPrint.format(field(decision, "authority_reason")));
            }
            return new Gate(true, "approval", "approved by " + GbPrint.format(field(approval, "by")));
        }
        return new Gate(true, "none", "within delegated authority");
    }

    public static Map<String, Object> would(Object decision, Object context, Object rehearsal) {
        Gate g = gate(decision, context, rehearsal);
        return snapshot(record("would_act", g.allowed(), "needs", g.needs(), "reason", g.reason(),
                "recommendation", field(decision, "recommendation")));
    }

    public static Map<String, Object> rehearsal(Object spec) {
        if (!(spec instanceof Map<?, ?>)) throw error(96, 13, "automation.rehearsal expects a record");
        for (String key : List.of("periods", "fired")) {
            if (field(spec, key) == UNKNOWN) throw error(100, 17, "automation.rehearsal needs a " + key);
        }
        Object periods = field(spec, "periods");
        Object fired = field(spec, "fired");
        if (ordered(periods, num(1), 105, 20) == GbNumber.Order.LESS) {
            throw error(106, 13, "automation.rehearsal: periods must be at least 1");
        }
        if (ordered(fired, periods, 108, 18) == GbNumber.Order.GREATER) {
            throw error(109, 13, "automation.rehearsal: fired on " + GbPrint.format(fired) + " of " + GbPrint.format(periods)
                    + " periods -- a process cannot fire more often than it ran");
        }
        Object falseAlarms = field(spec, "false_alarms");
        Object rate = UNKNOWN;
        if (falseAlarms != UNKNOWN) {
            if (ordered(falseAlarms, fired, 116, 29) == GbNumber.Order.GREATER) {
                throw error(117, 17, "automation.rehearsal: " + GbPrint.format(falseAlarms) + " false alarms out of "
                        + GbPrint.format(fired) + " firings");
            }
            rate = ((GbNumber) falseAlarms).divide((GbNumber) periods);
        }
        return snapshot(record("periods", periods, "fired", fired, "false_alarms", falseAlarms,
                "missed", field(spec, "missed"), "needed_approval", field(spec, "needed_approval"),
                "false_alarm_rate", rate));
    }

    public static Map<String, Object> execute(Object decision, Object context, Object rehearsal,
                                               Function<Map<String, Object>, ?> executor) {
        Gate g = gate(decision, context, rehearsal);
        if (!g.allowed()) throw error(136, 13, "automation.execute refused: " + g.reason());
        var d = snapshot((Map<?, ?>) decision);
        var c = snapshot((Map<?, ?>) context);
        Object r = copy(rehearsal);
        Object result = executor.apply(d);
        Object approval = field(c, "approval");
        if (approval == UNKNOWN) approval = record("by", "delegated authority", "at", UNKNOWN);
        return Reasoning.action(record("decision", d, "context", c, "rehearsal", r,
                "authority", record("needed", field(d, "authority_required"), "granted_by", field(approval, "by", 151, 75),
                        "reason", g.reason()),
                "result", result,
                "provenance", Reasoning.provenance(record("method", "execute/gated", "rows", num(1),
                        "parameters", record("recommendation", field(d, "recommendation"),
                                "expected_value", field(d, "expected_value"),
                                "rehearsed_periods", field(r, "periods", 159, 61)),
                        "assumptions", List.of("the executor reports its own success honestly")))));
    }

    public static Map<String, Object> assign(Object key, Object holdoutRate) {
        if (!(holdoutRate instanceof GbNumber rate) || rate.compare(num(0)) == GbNumber.Order.LESS
                || atLeast(rate.compare(num(1)))) {
            throw error(176, 13, "automation.assign: holdout_rate must be at least 0 and below 1 -- holding everything"
                    + " back means never acting");
        }
        if (rate.compare(num(0)) == GbNumber.Order.EQUAL) {
            return snapshot(record("arm", "treat", "key", key,
                    "why", "no holdout declared; nothing can be learned about whether acting helps"));
        }
        var bucket = num(hash(GbPrint.format(key)) % 1000).divide(num(1000));
        if (bucket.compare(rate) == GbNumber.Order.LESS) {
            return snapshot(record("arm", "holdout", "key", key,
                    "why", "held back deliberately, so the effect of acting is measurable"));
        }
        return snapshot(record("arm", "treat", "key", key, "why", "assigned to act"));
    }

    private static long hash(String text) {
        long h = 5381;
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        for (int i = 0, n = text.codePointCount(0, text.length()); i < n; i++) {
            h = (h * 33 + Byte.toUnsignedInt(bytes[i])) % 1_000_003;
        }
        h ^= h << 7;
        h ^= h >>> 11;
        return (h * 2_654_435 + 12_345) % 1_000_003;
    }

    public static Map<String, Object> observe(Object action, Object measured) {
        if (!(action instanceof Map<?, ?> fields) || field(action, "decision") == UNKNOWN) {
            throw error(223, 13, "automation.observe expects an Action");
        }
        if (!(measured instanceof Map<?, ?>)) throw error(226, 13, "automation.observe expects a measurement record");
        Object expected = field(field(action, "decision"), "expected_value", 228, 35);
        Object observed = field(measured, "value");
        if (observed == UNKNOWN) {
            throw error(231, 13, "automation.observe: the measurement needs a `value` -- an outcome without"
                    + " a measurement is a memory (design R7)");
        }
        var result = new LinkedHashMap<>(snapshot(fields));
        Object met = expected == UNKNOWN ? UNKNOWN : atLeast(ordered(observed, expected, 242, 27));
        result.put("outcome", Reasoning.outcome(record("expected", expected, "observed", observed,
                "measured_at", field(measured, "at"), "holdout", field(measured, "holdout"), "met", met)));
        return Collections.unmodifiableMap(result);
    }

    private static boolean atLeast(GbNumber.Order order) {
        return order == GbNumber.Order.EQUAL || order == GbNumber.Order.GREATER;
    }

    private static GbNumber.Order ordered(Object a, Object b, int line, int column) {
        if (a == UNKNOWN || b == UNKNOWN) throw runtimeError(line, column, "unknown cannot be used as a condition");
        if (a instanceof GbNumber x && b instanceof GbNumber y) return x.compare(y);
        if ((a instanceof GbNumber || a instanceof Boolean) && (b instanceof GbNumber || b instanceof Boolean)) {
            return numericComparisonValue(a).compare(numericComparisonValue(b));
        }
        int comparison;
        if (a instanceof String x && b instanceof String y) {
            comparison = Arrays.compareUnsigned(x.getBytes(StandardCharsets.UTF_8),
                    y.getBytes(StandardCharsets.UTF_8));
        } else if (a instanceof Money x && b instanceof Money y) {
            comparison = x.compareTo(y);
        } else if (a instanceof GbDateTime x && b instanceof GbDateTime y) {
            comparison = x.compareTo(y);
        } else {
            String left = a instanceof String || b instanceof String ? "string" : GbKinds.type(a);
            String right = a instanceof String ? GbKinds.type(b) : b instanceof String ? GbKinds.type(a) : GbKinds.type(b);
            throw runtimeError(line, column, "a " + left + " and a " + right
                    + " have no order; = and != answer, the ordering operators do not");
        }
        return comparison < 0 ? GbNumber.Order.LESS
                : comparison > 0 ? GbNumber.Order.GREATER : GbNumber.Order.EQUAL;
    }

    private static GbNumber numericComparisonValue(Object value) {
        return GbNumber.inexact(value instanceof GbNumber n ? n.doubleValue() : Boolean.TRUE.equals(value) ? 1 : 0);
    }

    private static Object field(Object record, String key) {
        var fields = (Map<?, ?>) record;
        return fields.containsKey(key) ? fields.get(key) : UNKNOWN;
    }

    private static Object field(Object record, String key, int line, int column) {
        if (record instanceof Map<?, ?>) return field(record, key);
        if (record instanceof List<?>) throw runtimeError(line, column, "indexing an array expected number but got string");
        throw runtimeError(line, column, "indexing expected array or record but got " + GbKinds.type(record)
                + (record instanceof String ? "; use mid for part of a string" : ""));
    }

    private static Map<String, Object> snapshot(Map<?, ?> fields) {
        var result = new LinkedHashMap<String, Object>();
        fields.forEach((key, value) -> result.put((String) key, copy(value)));
        return Collections.unmodifiableMap(result);
    }

    private static Object copy(Object value) {
        if (value instanceof Map<?, ?> fields) return snapshot(fields);
        if (value instanceof List<?> list) return list.stream().map(Automation::copy).toList();
        return value;
    }

    private static GbRuntimeException error(int line, int column, String message) {
        return new GbRuntimeException(2000, message, "stdlib/automation.bas", line, column);
    }

    private static GbRuntimeException runtimeError(int line, int column, String message) {
        return new GbRuntimeException(1003, message, "stdlib/automation.bas", line, column);
    }
}
