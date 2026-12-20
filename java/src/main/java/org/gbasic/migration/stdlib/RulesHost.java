package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.Money;

import java.nio.charset.StandardCharsets;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.regex.Pattern;

import static org.gbasic.migration.stdlib.RulesData.*;

final class RulesHost {
    private static final int UNORDERED = 2;
    private static final Pattern NUMBER_TEXT = Pattern.compile(
            "[ \t\r\n]*[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?[ \t\r\n]*");
    private RulesHost() {}

    static void warn(int code) {
        String message = code == 2122 ? "number and text are not equal; convert one side to compare them as numbers"
                : "exact result is out of range; the answer is inexact";
        System.err.println("warning " + code + ": " + message);
    }

    private static boolean numeric(Object v) { return v instanceof GbNumber || v instanceof Number; }

    private static GbNumber number(Object v, String message) {
        if (v instanceof GbNumber n) return n;
        if (v instanceof Double || v instanceof Float) return GbNumber.inexact(((Number) v).doubleValue());
        if (v instanceof Number n) return GbNumber.integer(n.longValue());
        throw error(message);
    }

    private static GbNumber arithmetic(Object v, String op) {
        return number(v, "arithmetic operator '" + op + "' expected number but got " + type(v));
    }

    static Object binary(String op, Object a, Object b, IntConsumer warning) {
        if (List.of("=", "<", "<=", ">", ">=").contains(op)) {
            if (op.equals("=") && (a instanceof String s && numeric(b) && NUMBER_TEXT.matcher(s).matches()
                    || b instanceof String t && numeric(a) && NUMBER_TEXT.matcher(t).matches())) warning.accept(2122);
            int order = compare(a, b, op.equals("="));
            if (order == UNORDERED) return false;
            return switch (op) {
                case "=" -> order == 0;
                case "<" -> order < 0;
                case "<=" -> order <= 0;
                case ">" -> order > 0;
                default -> order >= 0;
            };
        }
        if (a instanceof GbDateTime date && b instanceof GbDuration d && (op.equals("+") || op.equals("-"))) {
            return date.plus(op.equals("+") ? d : negateDuration(d));
        }
        if (a instanceof GbDuration d && b instanceof GbDateTime date && op.equals("+")) return date.plus(d);
        if (a instanceof GbDateTime x && b instanceof GbDateTime y && op.equals("-")) {
            if (x.timeOnly() || y.timeOnly()) throw error("a time-only value has no epoch");
            return duration(0, ChronoUnit.SECONDS.between(y.value(), x.value()));
        }
        if (a instanceof GbDuration x && b instanceof GbDuration y) {
            if (op.equals("+")) return duration(months(x) + months(y), seconds(x) + seconds(y));
            if (op.equals("-")) return duration(months(x) - months(y), seconds(x) - seconds(y));
            if (op.equals("/")) return durationRatio(x, y);
        }
        if (a instanceof GbDuration d && numeric(b) && (op.equals("*") || op.equals("/"))) {
            return scaleDuration(d, arithmetic(b, op).doubleValue(), op.equals("/"));
        }
        if (numeric(a) && b instanceof GbDuration d && op.equals("*")) return scaleDuration(d, arithmetic(a, op).doubleValue(), false);
        if (op.equals("+") && (a instanceof String || b instanceof String)) return str(a) + str(b);
        if (a instanceof Money || b instanceof Money) return money(op, a, b);
        GbNumber x = arithmetic(a, op), y = arithmetic(b, op);
        return switch (op) {
            case "+" -> x.calculate(GbNumber.Operator.ADD, y, warning);
            case "-" -> x.calculate(GbNumber.Operator.SUBTRACT, y, warning);
            case "*" -> x.calculate(GbNumber.Operator.MULTIPLY, y, warning);
            case "/" -> x.divide(y);
            default -> throw error("operator is not evaluable: " + op);
        };
    }

    private static Money money(String op, Object a, Object b) {
        if (a instanceof Money x && b instanceof Money y) return switch (op) {
            case "+" -> x.add(y);
            case "-" -> x.subtract(y);
            default -> throw error("cannot use '" + op + "' between two money values");
        };
        Money m = a instanceof Money x ? x : (Money) b;
        Object other = a instanceof Money ? b : a;
        if (numeric(other)) {
            GbNumber n = arithmetic(other, op);
            if (op.equals("*") || op.equals("/") && a instanceof Money) {
                if (!Double.isFinite(n.doubleValue())) throw error("money scale factor is not a number");
                if (op.equals("*")) return m.multiply(n);
                if (n.doubleValue() >= 0) return m.divide(n);
                return negateMoney(m.divide(n.negate()));
            }
            throw error("cannot use '" + op + "' between money and a plain number; money needs a currency -- write {"
                    + m.currency().code() + "}\"0.00\" rather than 0");
        }
        throw error("cannot use '" + op + "' between money and " + type(other));
    }

    static Object negate(Object a) {
        if (a instanceof Money m) return negateMoney(m);
        if (a instanceof GbDuration d) return negateDuration(d);
        return arithmetic(a, "-").negate();
    }

    private static Money negateMoney(Money m) {
        if (m.units() == Long.MIN_VALUE) throw error("money value is out of range");
        return new Money(m.currency(), -m.units());
    }

    private static GbDuration negateDuration(GbDuration d) {
        try {
            return new GbDuration(Math.negateExact(d.years()), Math.negateExact(d.months()), Math.negateExact(d.weeks()),
                    Math.negateExact(d.days()), Math.negateExact(d.hours()), Math.negateExact(d.minutes()), Math.negateExact(d.seconds()));
        } catch (ArithmeticException e) {
            throw error("duration value is out of range");
        }
    }

    private static long months(GbDuration d) { return 12L * d.years() + d.months(); }
    private static long seconds(GbDuration d) {
        return 604800L * d.weeks() + 86400L * d.days() + 3600L * d.hours() + 60L * d.minutes() + d.seconds();
    }
    private static GbDuration duration(long m, long s) {
        return new GbDuration((int) (m / 12), (int) (m % 12), 0, (int) (s / 86400),
                (int) (s % 86400 / 3600), (int) (s % 3600 / 60), (int) (s % 60));
    }

    private static GbNumber durationRatio(GbDuration x, GbDuration y) {
        long a, b;
        if (months(x) == 0 && months(y) == 0) { a = seconds(x); b = seconds(y); }
        else if (seconds(x) == 0 && seconds(y) == 0) { a = months(x); b = months(y); }
        else throw error("a month has no fixed length, so a duration with months has no ratio to one with days or less; "
                    + "dates.between(a, b, \"months\") counts months between two dates");
        if (b == 0) throw error("division by zero");
        return a % b == 0 ? GbNumber.integer(a / b) : GbNumber.inexact((double) a / b);
    }

    private static GbDuration scaleDuration(GbDuration d, double n, boolean divide) {
        if (divide && n == 0) throw error("division by zero");
        double m = divide ? months(d) / n : months(d) * n, s = divide ? seconds(d) / n : seconds(d) * n;
        long mm = cRound(m), ss = cRound(s);
        if (Math.abs(m - mm) > 1e-9 * Math.max(1, Math.abs(m))) {
            throw error("cannot scale a duration with months or years by a non-integer");
        }
        if (Math.abs(s - ss) > 1e-9 * Math.max(1, Math.abs(s))) {
            String text = new java.math.BigDecimal(Double.toString(s), new java.math.MathContext(10)).stripTrailingZeros().toPlainString();
            throw error("that duration would be " + text + " seconds, and a duration holds whole seconds; "
                    + "round the seconds first, such as (1 second) * round(n)");
        }
        return duration(mm, ss);
    }

    private static long cRound(double v) {
        double shifted = v >= 0 ? v + .5 : v - .5;
        return shifted >= 0x1p63 || shifted < -0x1p63 || Double.isNaN(shifted) ? Long.MIN_VALUE : (long) shifted;
    }

    private static int compare(Object a, Object b, boolean eq) {
        if (a instanceof GbDateTime || b instanceof GbDateTime) {
            if (!(a instanceof GbDateTime x && b instanceof GbDateTime y)) throw error("date/time comparison requires date/time values");
            int k = Boolean.compare(x.timeOnly(), y.timeOnly());
            if (k == 0) k = x.timeOnly() ? x.value().toLocalTime().compareTo(y.value().toLocalTime()) : x.value().compareTo(y.value());
            if (k == 0) k = x.precision().compareTo(y.precision());
            return Integer.signum(k);
        }
        if (a instanceof GbDuration || b instanceof GbDuration) {
            if (!(a instanceof GbDuration x && b instanceof GbDuration y)) {
                if (eq) return UNORDERED;
                throw error("duration comparison requires duration values");
            }
            if (eq) return months(x) == months(y) && seconds(x) == seconds(y) ? 0 : UNORDERED;
            if (months(x) != 0 || months(y) != 0) throw error("a month has no fixed length; compare exact durations or use dates.between");
            return Long.compare(seconds(x), seconds(y));
        }
        if (a instanceof Money || b instanceof Money) {
            if (!(a instanceof Money x && b instanceof Money y)) throw error("money comparison requires money values");
            return eq ? x.equals(y) ? 0 : UNORDERED : x.compareTo(y);
        }
        if (a instanceof List<?> || b instanceof List<?> || a instanceof Map<?, ?> || b instanceof Map<?, ?>) {
            if (eq) return storageEqual(a, b) ? 0 : UNORDERED;
            throw error((a instanceof List<?> || b instanceof List<?> ? "arrays" : "records") + " support only = and !=");
        }
        if (a instanceof String x && b instanceof String y) {
            return Integer.signum(Arrays.compareUnsigned(x.getBytes(StandardCharsets.UTF_8), y.getBytes(StandardCharsets.UTF_8)));
        }
        if (a instanceof String || b instanceof String) {
            if (eq) return UNORDERED;
            throw error("a string and a " + type(a instanceof String ? b : a)
                    + " have no order; = and != answer, the ordering operators do not");
        }
        GbNumber x = a instanceof Boolean bool ? GbNumber.integer(bool ? 1 : 0) : arithmetic(a, "=");
        GbNumber y = b instanceof Boolean bool ? GbNumber.integer(bool ? 1 : 0) : arithmetic(b, "=");
        return switch (x.compare(y)) {
            case LESS -> -1;
            case EQUAL -> 0;
            case GREATER -> 1;
            case UNORDERED -> UNORDERED;
        };
    }

    private static boolean storageEqual(Object a, Object b) {
        if (a == b) return true;
        if (numeric(a) && numeric(b)) {
            GbNumber x = arithmetic(a, "="), y = arithmetic(b, "=");
            return x.compare(y) == GbNumber.Order.EQUAL || Double.isNaN(x.doubleValue()) && Double.isNaN(y.doubleValue());
        }
        if (a instanceof List<?> x && b instanceof List<?> y) {
            if (x.size() != y.size()) return false;
            for (int i = 0; i < x.size(); i++) if (!storageEqual(x.get(i), y.get(i))) return false;
            return true;
        }
        if (a instanceof Map<?, ?> x && b instanceof Map<?, ?> y) {
            if (!x.keySet().equals(y.keySet())) return false;
            for (Object k : x.keySet()) if (!storageEqual(x.get(k), y.get(k))) return false;
            return true;
        }
        return a.equals(b);
    }

    static Object call(String fn, List<?> vals, IntConsumer warning) {
        return switch (fn) {
            case "min", "max" -> extreme(fn, vals);
            case "abs" -> {
                GbNumber n = number(at(vals, 0), "abs expects a number");
                if (n.kind() == GbNumber.Kind.INEXACT) yield GbNumber.inexact(Math.abs(n.doubleValue()));
                if (n.kind() == GbNumber.Kind.INTEGER && n.exactValue().longValue() == Long.MIN_VALUE) {
                    warning.accept(2112);
                    yield GbNumber.inexact(-n.doubleValue());
                }
                yield n.exactValue().signum() < 0 ? negate(n) : n;
            }
            case "round" -> {
                Object raw = at(vals, 0);
                Object places = vals.size() == 1 ? 0 : at(vals, 1);
                GbNumber n = number(raw, "round expects a number");
                yield round(n, number(places, "round places must be a number"));
            }
            default -> throw error("function is not registered: " + fn);
        };
    }

    private static Object extreme(String fn, List<?> vals) {
        if (vals.isEmpty()) throw error(fn + " expects a non-empty array");
        Object first = vals.get(0), best = first;
        String kind = type(first);
        for (Object v : vals) {
            String t = type(v);
            if (!List.of("number", "string", "boolean", "datetime", "money", "duration").contains(t)) {
                throw error(fn + " supports only scalar array values");
            }
            if (!t.equals(kind)) throw error(fn + " requires ordinary values to have the same type");
            if (v instanceof Money m && !m.currency().equals(((Money) first).currency())) {
                throw error(fn + " cannot order money in different currencies (" + ((Money) first).currency().code() + " and "
                        + m.currency().code() + ")");
            }
            if (v instanceof GbDuration d && months(d) != 0) {
                throw error(fn + " cannot order a duration carrying months or years, because a month has no fixed length; "
                        + "use exact durations or dates.between");
            }
            int order = compare(v, best, false);
            if (order == UNORDERED && numeric(v)) {
                order = Boolean.compare(Double.isNaN(arithmetic(v, "=").doubleValue()),
                        Double.isNaN(arithmetic(best, "=").doubleValue()));
            }
            if (order == (fn.equals("max") ? 1 : -1)) best = v;
        }
        return best;
    }

    private static GbNumber round(GbNumber n, GbNumber places) {
        double count = places.doubleValue();
        int want = count >= 0x1p31 || count < -0x1p31 || Double.isNaN(count) ? 0 : Math.max((int) count, 0);
        if (n.kind() == GbNumber.Kind.INTEGER) return n;
        if (n.kind() == GbNumber.Kind.DECIMAL) return n.roundExact(want);
        double scale = 1;
        for (int i = 0; i < Math.min(want, 309); i++) scale *= 10;
        double scaled = n.doubleValue() * scale;
        long rounded = cRound(scaled);
        return want == 0 && Math.abs(scaled) <= 0x1p53 ? GbNumber.integer(rounded) : GbNumber.inexact(rounded / scale);
    }
}
