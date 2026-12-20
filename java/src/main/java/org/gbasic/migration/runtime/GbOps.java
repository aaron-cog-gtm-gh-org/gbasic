package org.gbasic.migration.runtime;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Arrays;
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

    public record Site(String source, int line, int column) {
        public GbRuntimeException error(int code, String message) {
            return new GbRuntimeException(code, message, source, line, column);
        }
    }

    public static <T> T libraryCall(String library, String function, Site site, Supplier<T> call) {
        var frame = new GbRuntimeException.Frame(function, library, site.source(), site.line(), site.column());
        try {
            return call.get();
        } catch (GbRuntimeException error) {
            throw error.addFrame(frame);
        } catch (GbError error) {
            throw new GbRuntimeException((int) error.code(), error.getMessage(), error.source(),
                    (int) error.line(), (int) error.column()).addFrame(frame);
        }
    }

    public enum Comparison { EQ, NE, LT, LE, GT, GE }

    public static Object and(Object left, Supplier<Object> right, Site site) {
        if (left != UNKNOWN && !condition(left, site)) return false;
        Object result = right.get();
        if (result != UNKNOWN && !condition(result, site)) return false;
        return left == UNKNOWN || result == UNKNOWN ? UNKNOWN : true;
    }

    public enum Arithmetic {
        ADD("+"), SUBTRACT("-"), MULTIPLY("*"), DIVIDE("/");

        private final String symbol;

        Arithmetic(String symbol) {
            this.symbol = symbol;
        }
    }

    public static String type(Object value) {
        if (value == null || value == NOTHING) return "nothing";
        if (value == UNKNOWN) return "unknown";
        if (value instanceof GbNumber || value instanceof Number || value instanceof GbPrint.ExactDecimal) return "number";
        if (value instanceof Boolean) return "boolean";
        if (value instanceof Money) return "money";
        if (value instanceof GbDateTime) return "datetime";
        if (value instanceof GbDuration) return "duration";
        if (value instanceof String) return "string";
        if (value instanceof List<?>) return "array";
        if (value instanceof Map<?, ?> || value instanceof GbRecord) return "record";
        if (value instanceof GbFunction) return "function";
        return value.getClass().getSimpleName();
    }

    public static Object field(Object record, String key, Site site) {
        return field(record, key, site, site);
    }

    public static boolean has(Object record, String key, Site site) {
        if (record instanceof Map<?, ?> map) return map.containsKey(key);
        if (record instanceof GbRecord value) return value.has(key);
        throw site.error(1003, "has: first argument must be a record");
    }

    public static Object invokeNamed(String name, Object target, Site site, Object... arguments) {
        if (target instanceof GbFunction function) return function.invoke(arguments);
        throw site.error(1003, "undefined function: " + name
                + " -- no function, library function or builtin of that name is in scope at this call (has_builtin(\""
                + name + "\") asks without raising)");
    }

    public static java.util.Collection<?> recordValues(Object record, Site site) {
        if (record instanceof Map<?, ?> map) return map.values();
        if (record instanceof GbRecord value) return value.keys().stream().map(value::get).toList();
        throw site.error(1003, "keys: argument must be a record");
    }

    public static Object field(Object record, String key, Site site, Site statement) {
        if (record instanceof Map<?, ?> map) {
            if (map.containsKey(key)) return index(map, key, site);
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
            Object value = map.get(key);
            return value == null ? UNKNOWN : value;
        }
        if (container instanceof GbRecord record) {
            if (!(key instanceof String field)) {
                throw site.error(1003, "indexing a record expected string but got " + type(key));
            }
            return record.has(field) ? record.get(field) : UNKNOWN;
        }
        if (container instanceof List<?> list) {
            return nothingIfNull(list.get(arrayIndex(list, key, site)));
        }
        if (container instanceof String) {
            throw site.error(1003, "indexing expected array or record but got string; use mid for part of a string");
        }
        throw site.error(1003, "indexing expected array or record but got " + type(container));
    }

    public static int arrayIndex(List<?> list, Object key, Site site) {
        GbNumber number = number(key);
        if (number == null)
            throw site.error(1003, "indexing an array expected number but got " + type(key));
        double offset = number.doubleValue();
        if (offset > -1 && offset < list.size() && !list.isEmpty()) return (int) offset;
        throw site.error(1003, "array index out of range");
    }

    public static byte[] byteSlice(byte[] text, Object start, Object count, Site site) {
        GbNumber first = number(start);
        GbNumber length = number(count);
        if (first == null || length == null)
            throw site.error(1003, "byte_slice: expects a string, a number and an optional number");
        double at = first.doubleValue();
        double take = length.doubleValue();
        if (at != Math.floor(at) || take >= 0 && take != Math.floor(take))
            throw site.error(1003, "byte_slice: the start and count must be whole numbers");
        if (at < 0) throw site.error(1003, "byte_slice: the start may not be negative");
        int from = byteSliceBound(at, text.length);
        int available = text.length - from;
        int size = take < 0 || Double.isNaN(take) ? available : byteSliceBound(take, available);
        return Arrays.copyOfRange(text, from, from + size);
    }

    private static int byteSliceBound(double value, int limit) {
        // Match the audited native size_t conversion, then clamp to the actual bytes.
        return value >= 0x1p64 ? 0 : (int) Math.min(value, limit);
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

    public static List<?> iterable(Object value, Site site) {
        if (value instanceof List<?> list) return list;
        throw site.error(1003, "for in expects an array, a file, an sql block or a csv source");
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
            if (!a.currency().equals(b.currency())) throw currencyMismatch(site, "order", a, b);
            return ordered(op, a.compareTo(b));
        }
        if (left instanceof String a && right instanceof String b) return ordered(op, a.compareTo(b));
        String unorderedKind = unorderedKind(left, right);
        if (unorderedKind != null) {
            if (op == Comparison.EQ || op == Comparison.NE) return (op == Comparison.EQ) == storageEqual(left, right);
            throw site.error(1003, unorderedKind + " support only = and !=");
        }
        if (left instanceof String || right instanceof String) {
            if (op == Comparison.EQ || op == Comparison.NE) {
                GbWarnings.numericTextComparison(site, left, right);
                return op == Comparison.NE;
            }
            throw site.error(1003, "a string and a " + type(left instanceof String ? right : left)
                    + " have no order; = and != answer, the ordering operators do not");
        }
        GbNumber a = comparisonNumber(left);
        GbNumber b = comparisonNumber(right);
        if (a == null || b == null) throw site.error(1003, "values cannot be compared");
        if (left instanceof Boolean || right instanceof Boolean) {
            a = GbNumber.inexact(a.doubleValue());
            b = GbNumber.inexact(b.doubleValue());
        }
        return switch (a.compare(b)) {
            case LESS -> ordered(op, -1);
            case EQUAL -> ordered(op, 0);
            case GREATER -> ordered(op, 1);
            case UNORDERED -> op == Comparison.NE;
        };
    }

    private static boolean storageEqual(Object left, Object right) {
        if (left == right) return true;
        if (!type(left).equals(type(right))) return false;
        GbNumber a = number(left);
        GbNumber b = number(right);
        if (a != null && b != null) {
            return a.compare(b) == GbNumber.Order.EQUAL
                    || Double.isNaN(a.doubleValue()) && Double.isNaN(b.doubleValue());
        }
        if (left instanceof List<?> x && right instanceof List<?> y) {
            if (x.size() != y.size()) return false;
            for (int i = 0; i < x.size(); i++) {
                if (!storageEqual(x.get(i), y.get(i))) return false;
            }
            return true;
        }
        if ("record".equals(type(left))) {
            List<?> keys = recordKeys(left);
            List<?> otherKeys = recordKeys(right);
            if (keys.size() != otherKeys.size()) return false;
            for (Object key : keys) {
                if (!otherKeys.contains(key) || !storageEqual(recordValue(left, key), recordValue(right, key))) {
                    return false;
                }
            }
            return true;
        }
        return "nothing".equals(type(left)) || Objects.equals(left, right);
    }

    private static List<?> recordKeys(Object record) {
        return record instanceof GbRecord value ? value.keys() : List.copyOf(((Map<?, ?>) record).keySet());
    }

    private static Object recordValue(Object record, Object key) {
        return record instanceof GbRecord value ? value.get((String) key) : ((Map<?, ?>) record).get(key);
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
        return arithmetic(op, left, right, site, site);
    }

    public static Object arithmetic(Arithmetic op, Object left, Object right, Site site, Site durationScaleSite) {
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
            return scaleDuration(duration, b, true, durationScaleSite);
        }
        if (op == Arithmetic.MULTIPLY && left instanceof GbDuration duration && b != null) {
            return scaleDuration(duration, b, false, durationScaleSite);
        }
        if (op == Arithmetic.MULTIPLY && right instanceof GbDuration duration && a != null) {
            return scaleDuration(duration, a, false, durationScaleSite);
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
            if (op == Arithmetic.ADD || op == Arithmetic.SUBTRACT) {
                if (!x.currency().equals(y.currency())) {
                    throw currencyMismatch(site, op == Arithmetic.ADD ? "add" : "subtract", x, y);
                }
                return moneyOperation(site, () -> op == Arithmetic.ADD ? x.add(y) : x.subtract(y));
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

    private static GbRuntimeException currencyMismatch(Site site, String operation, Money left, Money right) {
        return site.error(1003, "cannot " + operation + " money in different currencies ("
                + left.currency().code() + " and " + right.currency().code() + ")");
    }

    private static <T> T moneyOperation(Site site, Supplier<T> operation) {
        try {
            return operation.get();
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
        if (n == null) throw site.error(1003, "floor expects a number");
        if (n.kind() == GbNumber.Kind.INTEGER) return n;
        if (n.kind() == GbNumber.Kind.DECIMAL) {
            BigInteger floored = n.exactValue().setScale(0, RoundingMode.FLOOR).toBigIntegerExact();
            return floored.bitLength() <= 63 ? GbNumber.integer(floored.longValueExact())
                    : GbNumber.inexact(floored.doubleValue());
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
