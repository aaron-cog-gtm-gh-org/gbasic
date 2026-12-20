package org.gbasic.migration.stdlib;

import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import org.gbasic.migration.runtime.GbArrays;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbDurations;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

import static org.gbasic.migration.runtime.GbNumber.Kind.*;
import static org.gbasic.migration.runtime.GbNumber.Operator.*;
import static org.gbasic.migration.runtime.GbNumber.inexact;
import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.num;

final class StatsSemantics {
    private static final String SOURCE = "stdlib/stats.bas";
    private static final String MATRIX_SOURCE = "stdlib/matrix.bas";
    private static final long[] RNG = new long[4];
    private static final ThreadLocal<IntConsumer> WARNING_SINK = new ThreadLocal<>();
    private static boolean seeded;

    private StatsSemantics() {}

    static Object withWarnings(IntConsumer sink, Supplier<Object> operation) {
        var previous = WARNING_SINK.get();
        WARNING_SINK.set(sink);
        try {
            return operation.get();
        } finally {
            if (previous == null) WARNING_SINK.remove();
            else WARNING_SINK.set(previous);
        }
    }

    private static GbError error(int at, long code, String message) {
        return error(SOURCE, at, code, message);
    }

    private static GbError error(String source, int at, long code, String message) {
        return new GbError(message, code, source, at / 1000, at % 1000);
    }

    private static String type(Object value) {
        return value instanceof GbFunction ? "function" : GbKinds.type(value);
    }

    private static void warn(int at, int code, String message) {
        warn(SOURCE, at, code, message);
    }

    private static void warn(String source, int at, int code, String message) {
        var sink = WARNING_SINK.get();
        if (sink != null) sink.accept(code);
        else System.err.printf("warning: %s at %s:%d:%d [%d]%n", message, source, at / 1000, at % 1000, code);
    }

    private static IntConsumer overflow(String source, int at, String operation, boolean integers) {
        return code -> warn(source, at, code, "this " + operation + " of two exact " + (integers ? "integers" : "numbers")
                + " does not fit a whole number the runtime can hold, so the answer is approximate from here on");
    }

    private static GbNumber numeric(int at, Object x, String operation) {
        if (x instanceof GbNumber n) return n;
        throw error(at, 1003, operation + " expected number but got " + type(x));
    }

    private static double dbl(int at, Object x, String operation) {
        return numeric(at, x, operation).doubleValue();
    }

    private static Object arithmetic(int at, String sign, String operation, GbNumber.Operator op,
                                     Object left, Object right) {
        return arithmetic(SOURCE, at, sign, operation, op, left, right);
    }

    private static Object arithmetic(String source, int at, String sign, String operation, GbNumber.Operator op,
                                     Object left, Object right) {
        if (left == UNKNOWN || right == UNKNOWN) return UNKNOWN;
        String label = "arithmetic operator '" + sign + "'";
        if (!(left instanceof GbNumber a)) throw error(source, at, 1003, label + " expected number but got " + type(left));
        if (!(right instanceof GbNumber b)) throw error(source, at, 1003, label + " expected number but got " + type(right));
        return a.calculate(op, b, overflow(source, at, operation, a.kind() == INTEGER && b.kind() == INTEGER));
    }

    static Object plus(int at, Object left, Object right) {
        if (left instanceof String || right instanceof String) return GbPrint.format(left) + GbPrint.format(right);
        return arithmetic(at, "+", "sum", ADD, left, right);
    }

    static Object minus(int at, Object left, Object right) {
        if (left instanceof GbDateTime a && right instanceof GbDateTime b) return a.subtract(b);
        return arithmetic(at, "-", "difference", SUBTRACT, left, right);
    }

    static Object times(int at, Object left, Object right) {
        return arithmetic(at, "*", "product", MULTIPLY, left, right);
    }

    static Object divide(int at, Object left, Object right) {
        if (left == UNKNOWN || right == UNKNOWN) return UNKNOWN;
        GbNumber a = numeric(at, left, "arithmetic operator '/'");
        GbNumber b = numeric(at, right, "arithmetic operator '/'");
        if (b.doubleValue() == 0) throw error(at, 1002, "division by zero");
        return a.divide(b);
    }

    static Object negate(int at, Object x) {
        return x == UNKNOWN ? UNKNOWN : numeric(at, x, "unary minus").negate();
    }

    private static boolean same(Object left, Object right) {
        if (left == UNKNOWN || right == UNKNOWN) return left == right;
        return GbArrays.structurallyEqual(left, right);
    }

    static Object equal(int at, Object left, Object right) {
        return left == UNKNOWN || right == UNKNOWN ? UNKNOWN : same(left, right);
    }

    static Object unequal(int at, Object left, Object right) {
        return left == UNKNOWN || right == UNKNOWN ? UNKNOWN : !same(left, right);
    }

    private static Integer order(int at, String operator, Object left, Object right) {
        if (left == UNKNOWN || right == UNKNOWN) return null;
        if (left instanceof GbNumber a && right instanceof GbNumber b) {
            return switch (a.compare(b)) {
                case LESS -> -1;
                case EQUAL -> 0;
                case GREATER -> 1;
                case UNORDERED -> null;
            };
        }
        if (left instanceof String a && right instanceof String b) {
            return Arrays.compareUnsigned(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
        }
        if (left instanceof GbDateTime a && right instanceof GbDateTime b) return a.compareTo(b);
        throw error(at, 1003, "comparison operator '" + operator + "' cannot compare "
                + type(left) + " and " + type(right));
    }

    static Object less(int at, Object left, Object right) { return compare(at, "<", left, right); }
    static Object atMost(int at, Object left, Object right) { return compare(at, "<=", left, right); }
    static Object greater(int at, Object left, Object right) { return compare(at, ">", left, right); }
    static Object atLeast(int at, Object left, Object right) { return compare(at, ">=", left, right); }

    private static Object compare(int at, String op, Object left, Object right) {
        if (left == UNKNOWN || right == UNKNOWN) return UNKNOWN;
        Integer cmp = order(at, op, left, right);
        if (cmp == null) return false;
        return switch (op) {
            case "<" -> cmp < 0;
            case "<=" -> cmp <= 0;
            case ">" -> cmp > 0;
            case ">=" -> cmp >= 0;
            default -> throw new AssertionError(op);
        };
    }

    static boolean truth(int at, Object value) {
        if (value instanceof Boolean b) return b;
        if (value == UNKNOWN) throw error(at, 1003, "unknown cannot be used as a condition");
        if (value instanceof GbNumber n) return n.doubleValue() != 0;
        if (value instanceof String s) return !s.isEmpty();
        if (value instanceof List<?> values) return !values.isEmpty();
        if (value instanceof Map<?, ?> values) return !values.isEmpty();
        if (value instanceof GbDuration d) return GbDurations.months(d) != 0 || GbDurations.seconds(d) != 0;
        if (value instanceof Money money) return money.amount().signum() != 0;
        return value != NOTHING;
    }

    static int logic(int at, Object value) {
        if (value == UNKNOWN) return 2;
        return truth(at, value) ? 1 : 0;
    }

    static Object logicalValue(int at, Object value) {
        return value == UNKNOWN ? value : truth(at, value);
    }

    static Object unknownLogical(int at, Object right, boolean shortcut) {
        return right != UNKNOWN && truth(at, right) == shortcut ? shortcut : UNKNOWN;
    }

    static Object not(int at, Object value) {
        return value == UNKNOWN ? UNKNOWN : !truth(at, value);
    }

    static Object get(int at, Object target, Object key) {
        if (target instanceof List<?> values) {
            if (!(key instanceof GbNumber n)) {
                throw error(at, 1003, "indexing an array expected number but got " + type(key));
            }
            return values.get(index(at, n, values.size()));
        }
        if (target instanceof Map<?, ?> values) {
            if (!(key instanceof String)) {
                throw error(at, 1003, "indexing a record expected string but got " + type(key));
            }
            return values.containsKey(key) ? values.get(key) : UNKNOWN;
        }
        throw error(at, 1003, "indexing expected array or record but got " + type(target)
                + (target instanceof String ? "; use mid for part of a string" : ""));
    }

    private static int index(int at, GbNumber n, int size) {
        double value = n.doubleValue();
        int i = (int) value;
        if (!Double.isFinite(value) || i < 0 || i >= size) throw error(at, 1003, "array index out of range");
        return i;
    }

    static Object set(int at, Object target, Object value, Object... path) {
        return update(at, target, value, false, path, 0);
    }

    static Object appendAt(int at, Object target, Object value, Object... path) {
        return update(at, target, value, true, path, 0);
    }

    private static Object update(int at, Object target, Object value, boolean add, Object[] path, int depth) {
        if (depth == path.length) return add ? append(at, target, value) : value;
        Object key = path[depth];
        Object prior = !add && depth + 1 == path.length && target instanceof Map<?, ?> ? UNKNOWN : get(at, target, key);
        Object next = update(at, prior, value, add, path, depth + 1);
        if (target instanceof List<?> values && key instanceof GbNumber n) {
            List<Object> copy = new ArrayList<>(values);
            copy.set(index(at, n, copy.size()), next);
            return copy;
        }
        if (target instanceof Map<?, ?> values && key instanceof String) {
            Map<Object, Object> copy = new LinkedHashMap<>(values);
            copy.put(key, next);
            return copy;
        }
        throw error(at, 1003, "indexed assignment expects an array or record");
    }

    static List<?> iterable(int at, Object value) {
        return list(at, value, "for each");
    }

    private static List<?> list(int at, Object value, String operation) {
        if (value instanceof List<?> values) return values;
        throw error(at, 1003, operation + " expects an array");
    }

    static Object append(int at, Object value, Object item) {
        var copy = new ArrayList<Object>(list(at, value, "append"));
        copy.add(item);
        return copy;
    }

    static Object concat(int at, Object left, Object right) {
        var values = new ArrayList<Object>(list(at, left, "concat"));
        values.addAll(list(at, right, "concat"));
        return values;
    }

    static Object invoke(Object candidate, int at, Object... args) {
        if (!(candidate instanceof GbFunction function)) throw error(at, 1003, "expected function but got " + type(candidate));
        try {
            return function.invoke(args);
        } catch (IllegalArgumentException e) {
            throw error(at, 1003, e.getMessage());
        }
    }

    static boolean isArray(int at, Object x) { return x instanceof List<?>; }
    static boolean isRecord(int at, Object x) { return x instanceof Map<?, ?>; }
    static boolean isNumber(int at, Object x) { return x instanceof GbNumber; }
    static boolean isBoolean(int at, Object x) { return x instanceof Boolean; }
    static boolean isUnknown(int at, Object x) { return x == UNKNOWN; }

    static Object len(int at, Object x) {
        if (x instanceof List<?> values) return num(values.size());
        if (x instanceof Map<?, ?> values) return num(values.size());
        if (x instanceof String s) return num(s.codePointCount(0, s.length()));
        throw error(at, 1003, "len expects an array or string");
    }

    static Object keys(int at, Object x) {
        if (x instanceof Map<?, ?> values) return new ArrayList<>(values.keySet());
        throw error(at, 1003, "keys expects a record");
    }

    static boolean has(int at, Object x, Object key) {
        if (x instanceof Map<?, ?> values && key instanceof String) return values.containsKey(key);
        throw error(at, 1003, "has expects a record and a string");
    }

    static Object contains(int at, Object x, Object needle) {
        if (x instanceof List<?> values) return values.stream().anyMatch(item -> same(item, needle));
        if (x instanceof String s && needle instanceof String substring) return s.contains(substring);
        throw error(at, 1003, "contains expects an array or a string");
    }

    static Object unique(int at, Object x) {
        return GbArrays.unique(new ArrayList<>(list(at, x, "unique")));
    }

    static Object sort(int at, Object x) {
        try {
            return GbArrays.sort(new ArrayList<>(list(at, x, "sort")));
        } catch (IllegalArgumentException e) {
            throw error(at, 1003, e.getMessage());
        }
    }

    static Object string(int at, Object x) { return GbPrint.format(x); }

    private static double math(int at, Object x, String name) {
        if (x instanceof GbNumber n) return n.doubleValue();
        throw error(at, 1003, name + " expects a number");
    }

    static Object abs(int at, Object x) {
        GbNumber n = numeric(at, x, "abs");
        if (n.kind() == INEXACT) return inexact(Math.abs(n.doubleValue()));
        if (n.exactValue().signum() >= 0) return n;
        if (n.kind() == INTEGER && n.exactValue().longValueExact() == Long.MIN_VALUE) {
            warn(at, 2112, "the magnitude of this exact integer does not fit a whole number the runtime can hold,"
                    + " so the answer is approximate from here on");
        }
        return n.negate();
    }

    static Object floor(int at, Object x) {
        GbNumber n = numeric(at, x, "floor");
        if (n.kind() != INEXACT) return num(n.exactValue().setScale(0, RoundingMode.FLOOR).longValueExact());
        double value = Math.floor(n.doubleValue());
        return Math.abs(value) <= 0x1p53 ? num((long) value) : inexact(value);
    }

    static Object exp(int at, Object x) { return inexact(Math.exp(math(at, x, "exp"))); }
    static Object erfc(int at, Object x) { return inexact(Stats.erfc(math(at, x, "erfc"))); }
    static Object lgamma(int at, Object x) {
        double d = math(at, x, "lgamma");
        if (d <= 0 && d == Math.floor(d)) throw error(at, 1003, "lgamma of a non-positive integer");
        return inexact(Stats.logGamma(d));
    }

    static Object log(int at, Object x) {
        double d = math(at, x, "log");
        if (d <= 0) throw error(at, 1003, "log of a non-positive number");
        return inexact(Math.log(d));
    }

    static Object sqrt(int at, Object x) {
        double d = math(at, x, "sqrt");
        if (d < 0) throw error(at, 1003, "sqrt of a negative number");
        return inexact(Math.sqrt(d));
    }

    static Object pow(int at, Object x, Object y) {
        GbNumber base = numeric(at, x, "pow"), exponent = numeric(at, y, "pow");
        if (base.kind() == INTEGER && exponent.kind() == INTEGER && exponent.exactValue().signum() >= 0) {
            try {
                long left = exponent.exactValue().longValueExact(), value = 1;
                long factor = base.exactValue().longValueExact();
                while (left != 0) {
                    if ((left & 1) != 0) value = Math.multiplyExact(value, factor);
                    left >>>= 1;
                    if (left != 0) factor = Math.multiplyExact(factor, factor);
                }
                return num(value);
            } catch (ArithmeticException ignored) {
                warn(at, 2112, "this power of two exact integers does not fit a whole number the runtime can hold,"
                        + " so the answer is approximate from here on");
            }
        } else if (base.kind() == DECIMAL && exponent.kind() == INTEGER && exponent.exactValue().signum() >= 0) {
            long power = exponent.exactValue().longValueExact();
            GbNumber result = GbNumber.parse("1.0");
            if (power == 0) return result;
            result = base;
            for (long i = 1; i < power && result.kind() != INEXACT; i++) {
                result = result.calculate(MULTIPLY, base, code -> {});
            }
            if (result.kind() != INEXACT) return result;
        }
        return inexact(Math.pow(base.doubleValue(), exponent.doubleValue()));
    }

    private static List<GbNumber> numbers(int at, Object value, String name) {
        if (value instanceof List<?> values && values.stream().allMatch(GbNumber.class::isInstance)) {
            @SuppressWarnings("unchecked")
            List<GbNumber> result = (List<GbNumber>) values;
            if (!result.isEmpty()) return result;
            throw error(at, 1003, name + " expects a non-empty array");
        }
        throw error(at, 1003, name + " expects a numeric array");
    }

    static Object min(int at, Object x) { return extreme(at, x, true); }
    static Object max(int at, Object x) { return extreme(at, x, false); }

    private static GbNumber extreme(int at, Object x, boolean min) {
        var values = numbers(at, x, min ? "min" : "max");
        GbNumber best = values.get(0);
        for (GbNumber value : values) {
            if (value.compare(best) == (min ? GbNumber.Order.LESS : GbNumber.Order.GREATER)) best = value;
        }
        return best;
    }

    private static double sumDouble(List<GbNumber> values) {
        double sum = 0;
        for (GbNumber value : values) sum += value.doubleValue();
        return sum;
    }

    static Object sum(int at, Object x) {
        var values = numbers(at, x, "sum");
        if (values.stream().noneMatch(n -> n.kind() == INEXACT)) {
            boolean decimals = values.stream().anyMatch(n -> n.kind() == DECIMAL);
            GbNumber total = num(0);
            for (GbNumber value : values) {
                total = total.calculate(ADD, value, code -> {});
                if (total.kind() == INEXACT) break;
            }
            if (total.kind() != INEXACT) return total;
            double approx = sumDouble(values);
            if (!decimals || Math.abs(approx) >= 0x1p53) {
                warn(at, 2112, "this sum of exact " + (decimals ? "numbers" : "integers")
                        + " does not fit a whole number the runtime can hold, so the answer is approximate from here on");
            }
            return inexact(approx);
        }
        return inexact(sumDouble(values));
    }

    static Object mean(int at, Object x) {
        var values = numbers(at, x, "mean");
        return inexact(sumDouble(values) / values.size());
    }

    static Object variance(int at, Object x) { return dispersion(at, x, "variance", true, false); }
    static Object stdev(int at, Object x) { return dispersion(at, x, "stdev", true, true); }
    static Object pstdev(int at, Object x) { return dispersion(at, x, "pstdev", false, true); }

    private static Object dispersion(int at, Object x, String name, boolean sample, boolean root) {
        var values = numbers(at, x, name);
        int n = values.size();
        if (sample && n == 1) throw error(at, 1003, name + " requires at least two values");
        double mean = sumDouble(values) / n, sum = 0;
        for (GbNumber value : values) {
            double d = value.doubleValue() - mean;
            sum += d * d;
        }
        double variance = sum / (sample ? n - 1 : n);
        return inexact(root ? Math.sqrt(variance) : variance);
    }

    static Object correlation(int at, Object xs, Object ys) {
        List<GbNumber> x;
        List<GbNumber> y;
        try {
            x = numbers(at, xs, "correlation");
            y = numbers(at, ys, "correlation");
        } catch (GbError e) {
            throw error(at, 1003, "correlation expects two numeric arrays of equal length (>= 2)");
        }
        int n = x.size();
        if (n < 2 || n != y.size()) throw error(at, 1003, "correlation expects two numeric arrays of equal length (>= 2)");
        double mx = sumDouble(x) / n, my = sumDouble(y) / n, xx = 0, yy = 0, xy = 0;
        for (int i = 0; i < n; i++) {
            double dx = x.get(i).doubleValue() - mx, dy = y.get(i).doubleValue() - my;
            xx += dx * dx;
            yy += dy * dy;
            xy += dx * dy;
        }
        if (xx == 0 || yy == 0) throw error(at, 1003, "correlation is undefined for zero-variance data");
        return inexact(xy / (Math.sqrt(xx) * Math.sqrt(yy)));
    }

    static Object quantile(int at, Object x, Object cut) {
        List<GbNumber> values;
        if (!(cut instanceof GbNumber number)) throw error(at, 1003, "quantile expects a non-empty numeric array and a number");
        try {
            values = new ArrayList<>(numbers(at, x, "quantile"));
        } catch (GbError e) {
            throw error(at, 1003, "quantile expects a non-empty numeric array and a number");
        }
        double q = number.doubleValue();
        if (!(q >= 0 && q <= 1)) throw error(at, 1003, "quantile cut point is out of range");
        GbArrays.sort(values);
        double h = (values.size() - 1) * q;
        int lo = (int) h;
        if (h == lo) return values.get(lo);
        double a = values.get(lo).doubleValue(), b = values.get(lo + 1).doubleValue();
        return inexact(a + (h - lo) * (b - a));
    }

    static synchronized void seedRandom(GbNumber seed) {
        seedBits(Double.doubleToRawLongBits(seed.doubleValue()));
    }

    private static void seedBits(long bits) {
        for (int i = 0; i < RNG.length; i++) {
            bits += 0x9e3779b97f4a7c15L;
            long x = bits;
            x = (x ^ (x >>> 30)) * 0xbf58476d1ce4e5b9L;
            x = (x ^ (x >>> 27)) * 0x94d049bb133111ebL;
            RNG[i] = x ^ (x >>> 31);
        }
        seeded = true;
    }

    private static long randomBits() {
        if (!seeded) seedBits(ThreadLocalRandom.current().nextLong());
        long result = Long.rotateLeft(RNG[1] * 5, 7) * 9;
        long carry = RNG[1] << 17;
        RNG[2] ^= RNG[0];
        RNG[3] ^= RNG[1];
        RNG[1] ^= RNG[2];
        RNG[0] ^= RNG[3];
        RNG[2] ^= carry;
        RNG[3] = Long.rotateLeft(RNG[3], 45);
        return result;
    }

    static synchronized GbNumber random(int at) {
        return inexact((randomBits() >>> 11) * 0x1.0p-53);
    }

    static synchronized GbNumber randomInt(int at, Object lower, Object upper) {
        return randomInt(SOURCE, at, lower, upper);
    }

    static synchronized GbNumber randomInt(String source, int at, Object lower, Object upper) {
        double lo = math(at, lower, "random_int"), hi = math(at, upper, "random_int");
        if (lo != Math.floor(lo) || hi != Math.floor(hi)) {
            throw error(source, at, 1003, "random_int bounds must be whole numbers");
        }
        if (hi < lo) throw error(source, at, 1003, "random_int upper bound is below the lower bound");
        double width = hi - lo;
        // The native Linux build converts widths at or above 2^64 to zero.
        long unsignedWidth = width >= 0x1.0p64 ? 0 : width >= 0x1.0p63
                ? (long) (width - 0x1.0p63) | Long.MIN_VALUE : (long) width;
        long span = unsignedWidth + 1;
        if (span == 0) return inexact(lo);
        long threshold = Long.remainderUnsigned(-span, span);
        long bits;
        do {
            bits = randomBits();
        } while (Long.compareUnsigned(bits, threshold) < 0);
        long offset = Long.remainderUnsigned(bits, span);
        double magnitude = offset >= 0 ? (double) offset : ((offset >>> 1) | (offset & 1)) * 2.0;
        return inexact(lo + magnitude);
    }

    @SuppressWarnings("unchecked")
    private static List<List<GbNumber>> matrix(int at, Object x, String name) {
        return (List<List<GbNumber>>) list(at, x, name);
    }

    static Object matrixMatTranspose(int at, Object x) { return Matrix.matTranspose(matrix(at, x, "mat_transpose")); }
    static Object matrixMatIdentity(int at, Object x) { return Matrix.matIdentity(numeric(at, x, "mat_identity")); }

    static Object matrixMatInverse(int at, Object x) {
        return Matrix.matInverse(matrix(at, x, "mat_inverse"), overflow(MATRIX_SOURCE, 193047, "difference", true));
    }

    static Object matrixMatMul(int at, Object x, Object y) {
        return Matrix.<Object>matMul(matrix(at, x, "mat_mul"), matrix(at, y, "mat_mul"), num(0),
                (a, b) -> arithmetic(MATRIX_SOURCE, 65027, "+", "sum", ADD, a, b),
                (a, b) -> arithmetic(MATRIX_SOURCE, 65037, "*", "product", MULTIPLY, a, b));
    }

    static Object matrixMatVec(int at, Object x, Object y) {
        return Matrix.<Object>matVec(matrix(at, x, "mat_vec"), list(at, y, "mat_vec"), num(0),
                (a, b) -> arithmetic(MATRIX_SOURCE, 93023, "+", "sum", ADD, a, b),
                (a, b) -> arithmetic(MATRIX_SOURCE, 93033, "*", "product", MULTIPLY, a, b));
    }

}
