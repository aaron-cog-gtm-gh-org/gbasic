package org.gbasic.migration.runtime;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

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

    public record Site(String source, int line, int column) {
        public GbRuntimeException error(int code, String message) {
            return new GbRuntimeException(code, message, source, line, column);
        }
    }

    public enum Comparison { EQ, NE, LT, LE, GT, GE }

    public enum Arithmetic {
        ADD("+"), SUBTRACT("-"), MULTIPLY("*"), DIVIDE("/");

        private final String symbol;

        Arithmetic(String symbol) {
            this.symbol = symbol;
        }
    }

    public static String type(Object value) {
        if (value == null) return "nothing";
        if (value instanceof GbDateTime) return "datetime";
        if (value instanceof GbPrint.ExactDecimal) return "number";
        if (value instanceof GbRecord) return "record";
        if (value instanceof GbFunction) return "function";
        return typeName(value);
    }

    public static Object field(Object record, String key, Site site) {
        return field(record, key, site, site);
    }

    public static Object field(Object record, String key, Site site, Site statement) {
        if (record instanceof Map<?, ?>) {
            return dotField(record, key, site.source(), site.line(), statement.column(), site.column());
        } else if (record instanceof GbRecord value) {
            if (value.has(key)) return value.get(key);
        } else if (record instanceof List<?> rows) {
            List<Object> projected = new java.util.ArrayList<>(rows.size());
            for (int i = 0; i < rows.size(); i++) {
                Object row = rows.get(i);
                String kind = type(row);
                if (!"record".equals(kind)) {
                    String phrase = switch (kind) {
                        case "money", "nothing", "unknown" -> kind;
                        default -> ("aeiou".indexOf(kind.charAt(0)) < 0 ? "a " : "an ") + kind;
                    };
                    throw statement.error(1003, "projection `." + key
                            + "` expects every element to be a record; element " + i + " is " + phrase);
                }
                projected.add(index(row, key, site));
            }
            return projected;
        } else if (record instanceof GbDateTime || record instanceof GbDuration) {
            try {
                return record instanceof GbDateTime date ? GbCalendar.field(date, key)
                        : GbNumber.integer(GbDurations.field((GbDuration) record, key));
            } catch (GbTimeError error) {
                throw statement.error(1003, error.getMessage());
            }
        } else {
            throw statement.error(1003, "field access expects a record");
        }
        throw site.error(1003, "unknown record field: " + key);
    }

    public static Object index(Object container, Object key, Site site) {
        if (container instanceof Map<?, ?> map) {
            if (!(key instanceof String)) {
                throw site.error(1003, "indexing a record expected string but got " + type(key));
            }
            return indexField(map, (String) key);
        }
        if (container instanceof GbRecord record) {
            if (!(key instanceof String field)) {
                throw site.error(1003, "indexing a record expected string but got " + type(key));
            }
            return record.has(field) ? record.get(field) : UNKNOWN;
        }
        if (container instanceof List<?> list) {
            GbNumber number = number(key);
            if (number == null) {
                throw site.error(1003, "indexing an array expected number but got " + type(key));
            }
            double offset = number.doubleValue();
            int position = (int) offset;
            if (!Double.isFinite(offset) || position < 0 || position >= list.size()) {
                throw site.error(1003, "array index out of range");
            }
            return nothingIfNull(list.get(position));
        }
        if (container instanceof String) {
            return indexField(container, "", site.source(), site.line(), site.column());
        }
        throw site.error(1003, "indexing expected array or record but got " + type(container));
    }

    public static boolean condition(Object value, Site site) {
        if (value == UNKNOWN) throw site.error(1003, "unknown cannot be used as a condition");
        if (value == NOTHING || value == null) return false;
        if (value instanceof Boolean bool) return bool;
        if (value instanceof String text) return !text.isEmpty();
        if (value instanceof List<?> list) return !list.isEmpty();
        if (value instanceof Map<?, ?> map) return !map.isEmpty();
        if (value instanceof GbRecord record) return !record.fields().isEmpty();
        if (value instanceof Money money) return money.units() != 0;
        if (value instanceof GbDuration duration) return !duration.isZero();
        GbNumber number = number(value);
        return number == null || number.doubleValue() != 0;
    }

    public static int count(Object value, Site site) {
        if (value instanceof List<?> list) return list.size();
        if (value instanceof Map<?, ?> map) return map.size();
        if (value instanceof GbRecord record) return record.fields().size();
        if (value instanceof String text) {
            int end = text.indexOf(0);
            return (end < 0 ? text : text.substring(0, end)).getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        }
        throw site.error(1003, "count: argument must be a string, array, or record");
    }

    public static Object compare(Comparison op, Object left, Object right, Site site) {
        left = nothingIfNull(left);
        right = nothingIfNull(right);
        if (left == UNKNOWN || right == UNKNOWN) return UNKNOWN;
        if (left instanceof GbDateTime || right instanceof GbDateTime) {
            if (left instanceof GbDateTime a && right instanceof GbDateTime b) return ordered(op, a.compareTo(b));
            throw site.error(1003, "date/time comparison requires date/time values");
        }
        if (left instanceof GbDuration || right instanceof GbDuration) {
            if (left instanceof GbDuration a && right instanceof GbDuration b) {
                if (op == Comparison.EQ || op == Comparison.NE) return (op == Comparison.EQ) == a.sameLength(b);
                if (a.calendarMonths() != 0 || b.calendarMonths() != 0) {
                    throw site.error(1003,
                            "a month has no fixed length; compare exact durations or use dates.between");
                }
                return ordered(op, Long.compare(fixedSeconds(a), fixedSeconds(b)));
            }
            if (op == Comparison.EQ || op == Comparison.NE) return op == Comparison.NE;
            throw site.error(1003, "duration comparison requires duration values");
        }
        if (left instanceof Money || right instanceof Money) {
            if (!(left instanceof Money a) || !(right instanceof Money b)) {
                throw site.error(1003, "money comparison requires money values");
            }
            if (op == Comparison.EQ || op == Comparison.NE) return (op == Comparison.EQ) == a.equals(b);
            return ordered(op, compareMoneyCondition(a, b, site.source(), site.line(), site.column(), site.column()));
        }
        if (left instanceof String a && right instanceof String b) return ordered(op, a.compareTo(b));
        String unorderedKind = unorderedKind(left, right);
        if (unorderedKind != null) {
            if (op == Comparison.EQ || op == Comparison.NE) return (op == Comparison.EQ) == Objects.equals(left, right);
            throw site.error(1003, unorderedKind + " support only = and !=");
        }
        if (left instanceof String || right instanceof String) {
            if (op == Comparison.EQ || op == Comparison.NE) return op == Comparison.NE;
            throw site.error(1003, "a string and a " + type(left instanceof String ? right : left)
                    + " have no order; = and != answer, the ordering operators do not");
        }
        GbNumber a = comparisonNumber(left);
        GbNumber b = comparisonNumber(right);
        if (a == null || b == null) throw site.error(1003, "values cannot be compared");
        return switch (a.compare(b)) {
            case LESS -> ordered(op, -1);
            case EQUAL -> ordered(op, 0);
            case GREATER -> ordered(op, 1);
            case UNORDERED -> op == Comparison.NE;
        };
    }

    private static String unorderedKind(Object left, Object right) {
        if (left instanceof List<?> || right instanceof List<?>) return "arrays";
        if ("record".equals(type(left)) || "record".equals(type(right))) return "records";
        if (left instanceof GbFunction || right instanceof GbFunction) return "functions";
        if (left == NOTHING || right == NOTHING) return "unknown and nothing";
        return null;
    }

    private static boolean ordered(Comparison op, int cmp) {
        return switch (op) {
            case EQ -> cmp == 0;
            case NE -> cmp != 0;
            case LT -> cmp < 0;
            case LE -> cmp <= 0;
            case GT -> cmp > 0;
            case GE -> cmp >= 0;
        };
    }

    public static Object arithmetic(Arithmetic op, Object left, Object right, Site site) {
        if (op == Arithmetic.ADD && (left instanceof String || right instanceof String)) {
            return GbPrint.format(nothingIfNull(left)) + GbPrint.format(nothingIfNull(right));
        }
        if (left == UNKNOWN || right == UNKNOWN) return UNKNOWN;
        GbNumber a = number(left);
        GbNumber b = number(right);
        if (left instanceof GbDateTime date && right instanceof GbDuration duration) {
            if (op == Arithmetic.ADD) return date.plus(duration);
            if (op == Arithmetic.SUBTRACT) return date.plus(duration.scale(-1));
        }
        if (op == Arithmetic.ADD && left instanceof GbDuration duration && right instanceof GbDateTime date) {
            return date.plus(duration);
        }
        if (op == Arithmetic.SUBTRACT && left instanceof GbDateTime x && right instanceof GbDateTime y) {
            return x.subtract(y);
        }
        if (left instanceof GbDuration x && right instanceof GbDuration y) {
            if (op == Arithmetic.ADD) return x.plus(y);
            if (op == Arithmetic.SUBTRACT) return x.plus(y.negate());
            if (op == Arithmetic.DIVIDE) return durationRatio(x, y, site);
        }
        if (op == Arithmetic.DIVIDE && left instanceof GbDuration duration && b != null) {
            return scaleDuration(duration, b, true, site);
        }
        if (op == Arithmetic.MULTIPLY && left instanceof GbDuration duration && b != null) {
            return scaleDuration(duration, b, false, site);
        }
        if (op == Arithmetic.MULTIPLY && right instanceof GbDuration duration && a != null) {
            return scaleDuration(duration, a, false, site);
        }
        if (left instanceof Money || right instanceof Money) return moneyArithmetic(op, left, right, a, b, site);
        if (a == null || b == null) {
            throw site.error(1003, "arithmetic operator '" + op.symbol + "' expected number but got "
                    + type(a == null ? left : right));
        }
        if (op == Arithmetic.DIVIDE) {
            if (b.doubleValue() == 0.0) throw site.error(1002, "division by zero");
            return a.divide(b);
        }
        GbNumber.Operator numberOp = GbNumber.Operator.valueOf(op.name());
        return a.calculate(numberOp, b, code ->
                GbWarnings.exactnessOverflow(site.source(), site.line(), site.column(), code, numberOp, a, b));
    }

    private static Object moneyArithmetic(Arithmetic op, Object left, Object right, GbNumber a, GbNumber b, Site site) {
        if (left instanceof Money x && right instanceof Money y) {
            if (op == Arithmetic.ADD) {
                return moneyOperation(site, () -> addMoney(x, y, site.source(), site.line(), site.column()));
            }
            if (op == Arithmetic.SUBTRACT) {
                return moneyOperation(site, () -> subtractMoney(x, y, site.source(), site.line(), site.column()));
            }
            throw site.error(1003, "cannot use '" + op.symbol + "' between two money values");
        }
        if (left instanceof Money money && b != null) {
            if (op == Arithmetic.MULTIPLY) return moneyOperation(site, () -> money.multiply(b));
            if (op == Arithmetic.DIVIDE) {
                if (b.doubleValue() == 0.0) throw site.error(1002, "division by zero");
                return moneyOperation(site, () -> money.divide(b));
            }
        }
        if (right instanceof Money money && a != null && op == Arithmetic.MULTIPLY) {
            return moneyOperation(site, () -> money.multiply(a));
        }
        Money money = left instanceof Money m ? m : (Money) right;
        String type = a != null || b != null ? "a plain number; money needs a currency -- write {"
                + money.currency().code() + "}\"0.00\" rather than 0" : type(left instanceof Money ? right : left);
        throw site.error(1003, "cannot use '" + op.symbol + "' between money and " + type);
    }

    private static GbNumber durationRatio(GbDuration left, GbDuration right, Site site) {
        long numerator, denominator;
        if (left.calendarMonths() == 0 && right.calendarMonths() == 0) {
            numerator = fixedSeconds(left);
            denominator = fixedSeconds(right);
        } else if (fixedSeconds(left) == 0 && fixedSeconds(right) == 0) {
            numerator = left.calendarMonths();
            denominator = right.calendarMonths();
        } else {
            throw site.error(1003, "a month has no fixed length, so a duration with months has no "
                    + "ratio to one with days or less; dates.between(a, b, \"months\") counts months between two dates");
        }
        if (denominator == 0) throw site.error(1003, "division by zero");
        return numerator % denominator == 0 ? GbNumber.integer(numerator / denominator)
                : GbNumber.inexact((double) numerator / denominator);
    }

    private static long fixedSeconds(GbDuration duration) {
        return 604800L * duration.weeks() + 86400L * duration.days() + 3600L * duration.hours()
                + 60L * duration.minutes() + duration.seconds();
    }

    private static <T> T moneyOperation(Site site, Supplier<T> operation) {
        try {
            return operation.get();
        } catch (GbRuntimeException error) {
            throw error;
        } catch (ArithmeticException | IllegalArgumentException error) {
            throw site.error(1003, error.getMessage());
        }
    }

    private static GbDuration scaleDuration(GbDuration duration, GbNumber factor, boolean divide, Site site) {
        try {
            return duration.scale(factor, divide);
        } catch (ArithmeticException | IllegalArgumentException error) {
            throw site.error(1003, error.getMessage());
        }
    }

    public static GbNumber floor(Object value, Site site) {
        GbNumber n = number(value);
        if (n == null || n.kind() != GbNumber.Kind.INEXACT) {
            return floorNumber(n, site.source(), site.line(), site.column());
        }
        double floored = Math.floor(n.doubleValue());
        return Math.abs(floored) <= 0x1p53 ? GbNumber.integer((long) floored) : GbNumber.inexact(floored);
    }

    private static GbNumber comparisonNumber(Object value) {
        return value instanceof Boolean bool ? GbNumber.integer(bool ? 1 : 0) : number(value);
    }

    public static GbNumber number(Object value) {
        if (value instanceof GbNumber n) return n;
        if (value instanceof Long || value instanceof Integer || value instanceof Short || value instanceof Byte) {
            return GbNumber.integer(((Number) value).longValue());
        }
        if (value instanceof BigDecimal decimal) return GbNumber.parse(decimal.toPlainString());
        if (value instanceof GbPrint.ExactDecimal decimal) return GbNumber.parse(decimal.value().toPlainString());
        if (value instanceof Number n) return GbNumber.inexact(n.doubleValue());
        return null;
    }

    private static Object nothingIfNull(Object value) {
        return value == null ? NOTHING : value;
    }
}
