package org.gbasic.migration.runtime;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Shared additive runtime value operations for gBASIC three-valued {@code unknown},
 * {@code nothing}, record indexing/dot field access, condition comparisons,
 * located arithmetic, and native type names.
 */
public final class GbOps {
    private GbOps() {}

    /** True iff {@code value} is gBASIC {@code unknown} (or unmapped Java {@code null}); false for {@code nothing}. */
    public static boolean isUnknown(Object value) {
        return value == null || value == UNKNOWN;
    }

    /** Record bracket indexing {@code rec["key"]}: missing key yields {@code UNKNOWN}. */
    public static Object indexField(Map<?, ?> record, String key) {
        if (!record.containsKey(key)) {
            return UNKNOWN;
        }
        Object v = record.get(key);
        return v == null ? UNKNOWN : v;
    }

    /** Located bracket indexing {@code expr["key"]}: raises 1003 on non-record/non-array, yields {@code UNKNOWN} on missing key. */
    public static Object indexField(Object containerObj, String key, String source, int line, int col) {
        if (containerObj instanceof Map<?, ?> rec) {
            return indexField(rec, key);
        }
        if (containerObj instanceof String) {
            throw new GbRuntimeException(
                    1003,
                    "indexing expected array or record but got string; use mid for part of a string",
                    source,
                    line,
                    col);
        }
        throw new GbRuntimeException(
                1003,
                "indexing expected array or record but got " + typeName(containerObj),
                source,
                line,
                col);
    }

    /** Record dot field access {@code rec.field}: raises located 1003 on non-record or missing field. */
    public static Object dotField(
            Object recordObj, String field, String source, int line, int accessCol, int fieldCol) {
        if (!(recordObj instanceof Map<?, ?> rec)) {
            throw new GbRuntimeException(1003, "field access expects a record", source, line, accessCol);
        }
        if (!rec.containsKey(field)) {
            throw new GbRuntimeException(1003, "unknown record field: " + field, source, line, fieldCol);
        }
        Object v = rec.get(field);
        return v == null ? UNKNOWN : v;
    }

    /** {@code for each x in expr}: requires a List, else raises located 1003. */
    public static List<?> requireIterable(Object value, String source, int line, int col) {
        if (value instanceof List<?> list) {
            return list;
        }
        throw new GbRuntimeException(
                1003,
                "for in expects an array, a file, an sql block or a csv source",
                source,
                line,
                col);
    }

    /**
     * Evaluates {@code if left = right then} with gBASIC three-valued {@code unknown}
     * and type-strict Money/DateTime equality semantics.
     */
    public static boolean equalsCondition(
            Object left, Object right, String source, int line, int condCol, int cmpCol) {
        Object l = left == null ? UNKNOWN : left;
        Object r = right == null ? UNKNOWN : right;
        if (l == UNKNOWN || r == UNKNOWN) {
            throw new GbRuntimeException(1003, "unknown cannot be used as a condition", source, line, condCol);
        }
        if ((l instanceof Money) != (r instanceof Money)) {
            throw new GbRuntimeException(1003, "money comparison requires money values", source, line, cmpCol);
        }
        if (l instanceof Money lm && r instanceof Money rm) {
            if (!lm.currency().equals(rm.currency())) {
                throw new GbRuntimeException(
                        1003,
                        "cannot compare money in different currencies (" + lm.currency().code() + " and " + rm.currency().code() + ")",
                        source,
                        line,
                        cmpCol);
            }
            return lm.compareTo(rm) == 0;
        }
        if ((l instanceof GbDateTime) != (r instanceof GbDateTime)) {
            throw new GbRuntimeException(1003, "date/time comparison requires date/time values", source, line, cmpCol);
        }
        if (l instanceof GbDateTime ld && r instanceof GbDateTime rd) {
            return ld.compareTo(rd) == 0;
        }
        if (l instanceof GbNumber ln && r instanceof GbNumber rn) {
            return ln.compare(rn) == GbNumber.Order.EQUAL;
        }
        return Objects.equals(l, r);
    }

    /** Evaluates ordering comparison {@code left <op> right} inside an {@code if} condition for Money. */
    public static int compareMoneyCondition(
            Object left, Object right, String source, int line, int condCol, int cmpCol) {
        Object l = left == null ? UNKNOWN : left;
        Object r = right == null ? UNKNOWN : right;
        if (l == UNKNOWN || r == UNKNOWN) {
            throw new GbRuntimeException(1003, "unknown cannot be used as a condition", source, line, condCol);
        }
        if (!(l instanceof Money lm) || !(r instanceof Money rm)) {
            throw new GbRuntimeException(1003, "money comparison requires money values", source, line, cmpCol);
        }
        if (!lm.currency().equals(rm.currency())) {
            throw new GbRuntimeException(
                    1003,
                    "cannot order money in different currencies (" + lm.currency().code() + " and " + rm.currency().code() + ")",
                    source,
                    line,
                    cmpCol);
        }
        return lm.compareTo(rm);
    }

    /** Evaluates ordering comparison {@code left <op> right} inside an {@code if} condition for DateTime. */
    public static int compareDateTimeCondition(
            Object left, Object right, String source, int line, int condCol, int cmpCol) {
        Object l = left == null ? UNKNOWN : left;
        Object r = right == null ? UNKNOWN : right;
        if (l == UNKNOWN || r == UNKNOWN) {
            throw new GbRuntimeException(1003, "unknown cannot be used as a condition", source, line, condCol);
        }
        if (!(l instanceof GbDateTime ld) || !(r instanceof GbDateTime rd)) {
            throw new GbRuntimeException(1003, "date/time comparison requires date/time values", source, line, cmpCol);
        }
        return ld.compareTo(rd);
    }

    /**
     * Evaluates {@code left + right} where {@code left} is Money (or propagated {@code UNKNOWN}/String).
     * Preserves gBASIC {@code unknown} propagation, Money+String concatenation, currency mismatch, and located 1003 errors.
     */
    public static Object addMoney(Object left, Object right, String source, int line, int col) {
        Object l = left == null ? UNKNOWN : left;
        Object r = right == null ? UNKNOWN : right;
        if (l == UNKNOWN || r == UNKNOWN) {
            return UNKNOWN;
        }
        if (l instanceof Money lm && r instanceof Money rm) {
            if (!lm.currency().equals(rm.currency())) {
                throw new GbRuntimeException(
                        1003,
                        "cannot add money in different currencies (" + lm.currency().code() + " and " + rm.currency().code() + ")",
                        source,
                        line,
                        col);
            }
            return lm.add(rm);
        }
        if (l instanceof String || r instanceof String) {
            return GbPrint.format(l) + GbPrint.format(r);
        }
        if (l instanceof Money && (r instanceof GbNumber || r instanceof Number)) {
            throw new GbRuntimeException(
                    1003,
                    "cannot use '+' between money and a plain number; money needs a currency -- write {USD}\"0.00\" rather than 0",
                    source,
                    line,
                    col);
        }
        if (l instanceof Money) {
            throw new GbRuntimeException(
                    1003,
                    "cannot use '+' between money and " + typeName(r),
                    source,
                    line,
                    col);
        }
        throw new GbRuntimeException(
                1003,
                "cannot use '+' between " + typeName(l) + " and " + typeName(r),
                source,
                line,
                col);
    }

    /** Evaluates {@code left - right} where {@code left} is Money. */
    public static Object subtractMoney(Object left, Object right, String source, int line, int col) {
        Object l = left == null ? UNKNOWN : left;
        Object r = right == null ? UNKNOWN : right;
        if (l == UNKNOWN || r == UNKNOWN) {
            return UNKNOWN;
        }
        if (l instanceof Money lm && r instanceof Money rm) {
            if (!lm.currency().equals(rm.currency())) {
                throw new GbRuntimeException(
                        1003,
                        "cannot subtract money in different currencies (" + lm.currency().code() + " and " + rm.currency().code() + ")",
                        source,
                        line,
                        col);
            }
            return lm.subtract(rm);
        }
        throw new GbRuntimeException(
                1003,
                "cannot use '-' between " + typeName(l) + " and " + typeName(r),
                source,
                line,
                col);
    }

    /** Evaluates {@code left / right} where {@code left} is a GbNumber, preserving {@code UNKNOWN} and 1002/1003 diagnostics. */
    public static Object divideNumber(GbNumber left, Object right, String source, int line, int col) {
        Object r = right == null ? UNKNOWN : right;
        if (r == UNKNOWN) {
            return UNKNOWN;
        }
        if (!(r instanceof GbNumber rn)) {
            throw new GbRuntimeException(
                    1003,
                    "arithmetic operator '/' expected number but got " + typeName(r),
                    source,
                    line,
                    col);
        }
        if (rn.compare(GbNumber.integer(0)) == GbNumber.Order.EQUAL) {
            throw new GbRuntimeException(1002, "division by zero", source, line, col);
        }
        return left.divide(rn);
    }

    /** Evaluates {@code floor(value)}: requires a GbNumber, else raises located 1003. */
    public static GbNumber floorNumber(Object value, String source, int line, int col) {
        if (!(value instanceof GbNumber n)) {
            throw new GbRuntimeException(1003, "floor expects a number", source, line, col);
        }
        if (n.kind() == GbNumber.Kind.INTEGER) {
            return n;
        }
        if (n.kind() == GbNumber.Kind.DECIMAL) {
            BigInteger floored = n.exactValue().setScale(0, RoundingMode.FLOOR).toBigIntegerExact();
            if (floored.bitLength() <= 63) {
                return GbNumber.integer(floored.longValueExact());
            }
            return GbNumber.inexact(floored.doubleValue());
        }
        double d = Math.floor(n.doubleValue());
        if (Double.isFinite(d) && d >= Long.MIN_VALUE && d <= Long.MAX_VALUE) {
            return GbNumber.integer((long) d);
        }
        return GbNumber.inexact(d);
    }

    /** Returns the gBASIC runtime type name for diagnostic messages. */
    public static String typeName(Object value) {
        if (value == null || value == UNKNOWN) {
            return "unknown";
        }
        if (value == NOTHING) {
            return "nothing";
        }
        if (value instanceof GbNumber || value instanceof Number) {
            return "number";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof Money) {
            return "money";
        }
        if (value instanceof GbDateTime) {
            return "date";
        }
        if (value instanceof GbDuration) {
            return "duration";
        }
        if (value instanceof String) {
            return "string";
        }
        if (value instanceof List<?>) {
            return "array";
        }
        if (value instanceof Map<?, ?>) {
            return "record";
        }
        return value.getClass().getSimpleName();
    }
}
