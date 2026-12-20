package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.function.IntConsumer;
import java.util.regex.Pattern;

/** The three representations of a gBASIC number. Use compare() for language equality. */
public final class GbNumber {
    public enum Kind { INTEGER, DECIMAL, INEXACT }
    public enum Order { LESS, EQUAL, GREATER, UNORDERED }
    public enum Operator { ADD, SUBTRACT, MULTIPLY }

    private static final Pattern INTEGER = Pattern.compile("[+-]?[0-9]+");
    private static final Pattern NUMBER =
            Pattern.compile("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?");
    private static final double FIRST_UNSAFE = 0x1.0p53;
    private final Kind kind;
    private final long mantissa;
    private final int scale;
    private final double inexact;

    private GbNumber(Kind kind, long mantissa, int scale, double inexact) {
        this.kind = kind;
        this.mantissa = mantissa;
        this.scale = scale;
        this.inexact = inexact;
    }

    public static GbNumber integer(long value) {
        return new GbNumber(Kind.INTEGER, value, 0, 0);
    }

    public static GbNumber inexact(double value) {
        return new GbNumber(Kind.INEXACT, 0, 0, value);
    }

    public static GbNumber parse(String source) {
        String text = source.strip();
        if (!NUMBER.matcher(text).matches()) {
            throw new NumberFormatException("Expected decimal number: " + text);
        }
        if (INTEGER.matcher(text).matches()) {
            try {
                return integer(Long.parseLong(text));
            } catch (NumberFormatException overflow) {
                return inexact(Double.parseDouble(text));
            }
        }
        if (text.indexOf('e') >= 0 || text.indexOf('E') >= 0) {
            return inexact(Double.parseDouble(text));
        }
        BigDecimal normalized = new BigDecimal(text).stripTrailingZeros();
        if (normalized.signum() == 0 || normalized.scale() > 18) {
            return inexact(Double.parseDouble(text));
        }
        try {
            BigDecimal value = normalized.setScale(Math.max(1, normalized.scale()));
            long mantissa = value.unscaledValue().longValueExact();
            if (mantissa != Long.MIN_VALUE) {
                return decimal(mantissa, value.scale());
            }
        } catch (ArithmeticException overflow) {
            return inexact(Double.parseDouble(text));
        }
        return inexact(Double.parseDouble(text));
    }

    private static GbNumber decimal(long mantissa, int scale) {
        while (scale > 1 && mantissa % 10 == 0) {
            mantissa /= 10;
            scale--;
        }
        return new GbNumber(Kind.DECIMAL, mantissa, scale, 0);
    }

    public Kind kind() {
        return kind;
    }

    public BigDecimal exactValue() {
        if (kind == Kind.INEXACT) {
            throw new ArithmeticException("Expected an exact number");
        }
        return BigDecimal.valueOf(mantissa, scale);
    }

    public double doubleValue() {
        return kind == Kind.INEXACT ? inexact : exactValue().doubleValue();
    }

    public GbNumber roundExact(int places) {
        BigDecimal value = exactValue();
        int digits = Math.max(0, places);
        if (digits >= scale) {
            return this;
        }
        long rounded = value.setScale(digits, RoundingMode.HALF_UP).unscaledValue().longValueExact();
        return digits == 0 ? integer(rounded) : decimal(rounded, digits);
    }

    public GbNumber calculate(Operator op, GbNumber right, IntConsumer warning) {
        Objects.requireNonNull(warning);
        if (kind != Kind.INEXACT && right.kind != Kind.INEXACT) {
            try {
                if (scale == 0 && right.scale == 0) {
                    return integer(checked(op, mantissa, right.mantissa));
                }
                if (op == Operator.MULTIPLY) {
                    return multiplyDecimal(right);
                } else {
                    int digits = Math.max(scale, right.scale);
                    return decimal(checked(op, rescale(digits), right.rescale(digits)), digits);
                }
            } catch (ArithmeticException overflow) {
                // The source runtime falls through to binary arithmetic on checked overflow.
            }
            double result = binary(op, doubleValue(), right.doubleValue());
            if (scale == 0 && right.scale == 0 || Math.abs(result) >= FIRST_UNSAFE) {
                warning.accept(2112);
            }
            return inexact(result);
        }
        return inexact(binary(op, doubleValue(), right.doubleValue()));
    }

    private GbNumber multiplyDecimal(GbNumber right) {
        long product = Math.multiplyExact(mantissa, right.mantissa);
        int digits = scale + right.scale;
        while (digits > 18 && product % 10 == 0) {
            product /= 10;
            digits--;
        }
        if (digits > 18) throw new ArithmeticException("Decimal scale overflow");
        return decimal(product, digits);
    }

    public GbNumber pow(GbNumber exponent, IntConsumer warning) {
        Objects.requireNonNull(warning);
        if (exponent.kind == Kind.INTEGER && exponent.mantissa >= 0) {
            long n = exponent.mantissa;
            if (kind == Kind.INTEGER) {
                try {
                    long result = 1, factor = mantissa;
                    for (long remaining = n; remaining != 0; remaining >>= 1) {
                        if ((remaining & 1) != 0) result = Math.multiplyExact(result, factor);
                        if (remaining > 1) factor = Math.multiplyExact(factor, factor);
                    }
                    return integer(result);
                } catch (ArithmeticException overflow) {
                    warning.accept(2112);
                }
            } else if (kind == Kind.DECIMAL) {
                if (n == 0) return decimal(10, 1);
                if (mantissa == 0 || scale == 1 && (mantissa == 10 || mantissa == -10)) {
                    return mantissa < 0 && (n & 1) == 0 ? decimal(10, 1) : this;
                }
                try {
                    GbNumber result = integer(1);
                    for (long i = 0; i < n; i++) result = result.multiplyDecimal(this);
                    return result;
                } catch (ArithmeticException overflow) {
                    // Unlike integer power overflow, decimal power overflow is silent.
                }
            }
        }
        double base = doubleValue();
        return inexact(base == 1 ? 1 : Math.pow(base, exponent.doubleValue()));
    }

    private long rescale(int target) {
        return exactValue().setScale(target).unscaledValue().longValueExact();
    }

    private static long checked(Operator op, long left, long right) {
        return switch (op) {
            case ADD -> Math.addExact(left, right);
            case SUBTRACT -> Math.subtractExact(left, right);
            case MULTIPLY -> Math.multiplyExact(left, right);
        };
    }

    private static double binary(Operator op, double left, double right) {
        return switch (op) {
            case ADD -> left + right;
            case SUBTRACT -> left - right;
            case MULTIPLY -> left * right;
        };
    }

    public GbNumber round() {
        return round(0);
    }

    /** Rounds half away from zero to {@code places} decimal places (negative clamped to 0), matching src/eval.c. */
    public GbNumber round(int places) {
        if (kind == Kind.INTEGER) {
            return this;
        }
        if (kind == Kind.DECIMAL) {
            int want = Math.max(0, places);
            if (want >= scale) {
                return this;
            }
            long d = 1;
            for (int i = 0; i < scale - want; i++) {
                d *= 10L;
            }
            long q = mantissa / d;
            long r = mantissa % d;
            long ar = r < 0 ? -r : r;
            if (ar >= d - ar) {
                q += mantissa < 0 ? -1 : 1;
            }
            return want == 0 ? integer(q) : decimal(q, want);
        }
        double factor = 1.0;
        for (int i = 0; i < places; i++) {
            factor *= 10.0;
        }
        double scaled = inexact * factor;
        long rounded = scaled >= 0 ? (long) (scaled + 0.5) : (long) (scaled - 0.5);
        if (places <= 0 && Math.abs(scaled) <= FIRST_UNSAFE) {
            return integer(rounded);
        }
        return inexact((double) rounded / factor);
    }

    public GbNumber divide(GbNumber right) {
        double divisor = right.doubleValue();
        if (divisor == 0.0) {
            throw new ArithmeticException("division by zero");
        }
        return inexact(doubleValue() / divisor);
    }

    public GbNumber negate() {
        return switch (kind) {
            case INEXACT -> inexact(-inexact);
            case INTEGER -> mantissa == Long.MIN_VALUE ? inexact(-doubleValue()) : integer(-mantissa);
            case DECIMAL -> decimal(-mantissa, scale);
        };
    }

    public Order compare(GbNumber right) {
        if (kind != Kind.INEXACT && right.kind != Kind.INEXACT) {
            return order(exactValue().compareTo(right.exactValue()));
        }
        double a = doubleValue();
        double b = right.doubleValue();
        if (Double.isNaN(a) || Double.isNaN(b)) {
            return Order.UNORDERED;
        }
        if (kind == Kind.INTEGER && Double.isFinite(b)) {
            return order(exactValue().compareTo(new BigDecimal(b)));
        }
        if (right.kind == Kind.INTEGER && Double.isFinite(a)) {
            return order(new BigDecimal(a).compareTo(right.exactValue()));
        }
        return order(a < b ? -1 : a > b ? 1 : 0);
    }

    private static Order order(int cmp) {
        return cmp < 0 ? Order.LESS : cmp > 0 ? Order.GREATER : Order.EQUAL;
    }

    @Override
    public String toString() {
        return kind == Kind.INEXACT
                ? GbPrint.formatDouble(inexact)
                : exactValue().stripTrailingZeros().toPlainString();
    }
}
