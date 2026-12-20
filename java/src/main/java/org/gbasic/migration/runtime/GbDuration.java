package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.StringJoiner;

/** Authored components, not an implicit conversion of months to fixed seconds. */
public record GbDuration(int years, int months, int weeks, int days, int hours, int minutes, int seconds) {
    private static final String[] UNITS = {"year", "month", "week", "day", "hour", "minute", "second"};
    private static final long SECONDS_PER_DAY = 86400;

    public static GbDuration exactSeconds(long seconds) {
        return fromTotals(0, seconds);
    }

    public static GbDuration fromTotals(long months, long seconds) {
        long rest = seconds % SECONDS_PER_DAY;
        return new GbDuration((int) (months / 12), (int) (months % 12), 0,
                (int) (seconds / SECONDS_PER_DAY), (int) (rest / 3600),
                (int) (rest % 3600 / 60), (int) (rest % 60));
    }

    public long calendarMonths() {
        return 12L * years + months;
    }

    private long fixedSeconds() {
        return 604800L * weeks + SECONDS_PER_DAY * days + 3600L * hours + 60L * minutes + seconds;
    }

    public boolean isZero() {
        return calendarMonths() == 0 && fixedSeconds() == 0;
    }

    public GbDuration scale(long factor) {
        return fromTotals(calendarMonths() * factor, fixedSeconds() * factor);
    }

    public long totalSeconds() {
        if (years != 0 || months != 0) {
            throw new ArithmeticException("a month has no fixed length; total_seconds requires an exact duration");
        }
        return fixedSeconds();
    }

    public GbDuration negate() {
        return new GbDuration(-years, -months, -weeks, -days, -hours, -minutes, -seconds);
    }

    public GbDuration plus(GbDuration other) {
        return fromTotals(calendarMonths() + other.calendarMonths(), fixedSeconds() + other.fixedSeconds());
    }

    public boolean sameLength(GbDuration other) {
        return calendarMonths() == other.calendarMonths() && fixedSeconds() == other.fixedSeconds();
    }

    public GbDuration scale(GbNumber scalar, boolean divide) {
        double n = scalar.doubleValue();
        if (divide && n == 0) {
            throw new IllegalArgumentException("division by zero");
        }
        double monthResult = divide ? calendarMonths() / n : calendarMonths() * n;
        double secondResult = divide ? fixedSeconds() / n : fixedSeconds() * n;
        if (!wholeLong(monthResult)) {
            throw new IllegalArgumentException("cannot scale a duration with months or years by a non-integer");
        }
        if (!wholeLong(secondResult)) {
            throw new IllegalArgumentException("that duration would be " + decimal(secondResult)
                    + " seconds, and a duration holds whole seconds; round the seconds first, such as (1 second) * round(n)");
        }
        return fromTotals(round(monthResult), round(secondResult));
    }

    static long round(double n) {
        return n == -0x1p63 ? Long.MIN_VALUE : n < 0 ? -Math.round(-n) : Math.round(n);
    }

    private static boolean wholeLong(double n) {
        return n >= -0x1p63 && n < 0x1p63 && whole(n);
    }

    static boolean whole(double n) {
        return Double.isFinite(n) && Math.abs(n - round(n)) <= 1e-9 * Math.max(1, Math.abs(n));
    }

    static String decimal(double n) {
        if (!Double.isFinite(n)) {
            return GbPrint.formatDouble(n);
        }
        BigDecimal rounded = new BigDecimal(n).round(new MathContext(10, RoundingMode.HALF_EVEN)).stripTrailingZeros();
        int exponent = rounded.precision() - rounded.scale() - 1;
        return n != 0 && (exponent < -4 || exponent >= 10)
                ? rounded.movePointLeft(exponent).toPlainString()
                    + String.format(Locale.ROOT, "e%+03d", exponent)
                : rounded.toPlainString();
    }

    @Override
    public String toString() {
        int[] components = {years, months, weeks, days, hours, minutes, seconds};
        StringJoiner result = new StringJoiner(" ").setEmptyValue("0 seconds");
        for (int i = 0; i < components.length; i++) {
            int n = components[i];
            if (n != 0) {
                result.add(n + " " + UNITS[i] + (n == 1 || n == -1 ? "" : "s"));
            }
        }
        return result.toString();
    }
}
