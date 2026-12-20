package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Duration algebra over the (calendar months, exact seconds) pair of src/eval.c duration_totals.
 * Literals keep their authored components; computed results are canonical (no weeks).
 */
public final class GbDurations {
    private static final String[] UNITS = {"year", "month", "week", "day", "hour", "minute", "second"};

    private GbDurations() {}

    /** A duration literal as written, e.g. {@code "1 hour 30 minutes"}; components keep their units. */
    public static GbDuration literal(String text) {
        int[] parts = new int[7];
        boolean[] seen = new boolean[7];
        String[] words = text.trim().split("\\s+");
        if (words.length % 2 != 0 || text.isBlank()) {
            throw new IllegalArgumentException("Not a duration literal: " + text);
        }
        for (int i = 0; i < words.length; i += 2) {
            int amount = Integer.parseInt(words[i]);
            int unit = unitIndex(words[i + 1]);
            if (unit < 0 || seen[unit]) {
                throw new IllegalArgumentException("Not a duration literal: " + text);
            }
            seen[unit] = true;
            parts[unit] = amount;
        }
        return new GbDuration(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5], parts[6]);
    }

    private static int unitIndex(String word) {
        for (int k = 0; k < UNITS.length; k++) {
            if (word.equals(UNITS[k]) || word.equals(UNITS[k] + "s")) {
                return k;
            }
        }
        return -1;
    }

    public static long months(GbDuration d) {
        return 12L * d.years() + d.months();
    }

    public static long seconds(GbDuration d) {
        return (7L * d.weeks() + d.days()) * 86400L + 3600L * d.hours() + 60L * d.minutes() + d.seconds();
    }

    /** Canonical decomposition; Java's truncating division keeps signs consistent as C's does. */
    public static GbDuration fromTotals(long months, long seconds) {
        long rest = seconds % 86400;
        return new GbDuration((int) (months / 12), (int) (months % 12), 0, (int) (seconds / 86400),
                (int) (rest / 3600), (int) (rest % 3600 / 60), (int) (rest % 60));
    }

    public static GbDuration add(GbDuration left, GbDuration right) {
        return fromTotals(months(left) + months(right), seconds(left) + seconds(right));
    }

    public static GbDuration subtract(GbDuration left, GbDuration right) {
        return fromTotals(months(left) - months(right), seconds(left) - seconds(right));
    }

    public static GbDuration multiply(GbDuration d, double n) {
        return scale(d, n, false);
    }

    public static GbDuration divide(GbDuration d, double n) {
        return scale(d, n, true);
    }

    private static GbDuration scale(GbDuration d, double n, boolean divide) {
        if (divide && n == 0) {
            throw new GbTimeError("division by zero", "duration");
        }
        double scaledMonths = divide ? months(d) / n : months(d) * n;
        if (!whole(scaledMonths)) {
            throw new GbTimeError("cannot scale a duration with months or years by a non-integer", "duration");
        }
        double scaledSeconds = divide ? seconds(d) / n : seconds(d) * n;
        if (!whole(scaledSeconds)) {
            throw new GbTimeError("that duration would be " + formatG10(scaledSeconds)
                    + " seconds, and a duration holds whole seconds; round the seconds first, such as"
                    + " (1 second) * round(n)", "duration");
        }
        return fromTotals(Math.round(scaledMonths), Math.round(scaledSeconds));
    }

    private static boolean whole(double value) {
        return Math.abs(value - Math.round(value)) <= 1e-9 * Math.max(1.0, Math.abs(value));
    }

    /** C's {@code %.10g}: ten significant digits, trailing zeros removed. */
    static String formatG10(double value) {
        if (!Double.isFinite(value)) {
            return Double.isNaN(value) ? "nan" : (value < 0 ? "-inf" : "inf");
        }
        if (value == 0) {
            return "0";
        }
        BigDecimal rounded = new BigDecimal(value).round(new MathContext(10, RoundingMode.HALF_EVEN));
        int exponent = rounded.precision() - rounded.scale() - 1;
        if (exponent < -4 || exponent >= 10) {
            BigDecimal mantissa = rounded.movePointLeft(exponent).stripTrailingZeros();
            return mantissa.toPlainString() + String.format(Locale.ROOT, "e%+03d", exponent);
        }
        return rounded.stripTrailingZeros().toPlainString();
    }

    /** `=` on two durations: the canonical (months, seconds) pairs. */
    public static boolean equal(GbDuration left, GbDuration right) {
        return months(left) == months(right) && seconds(left) == seconds(right);
    }

    /** `=` beside any other value: a non-duration is never equal (so `contains` over a mixed array works). */
    public static boolean equal(GbDuration left, Object right) {
        return right instanceof GbDuration other && equal(left, other);
    }

    /** Ordering: a total order on exact durations; a month-bearing operand is refused. */
    public static int compare(GbDuration left, GbDuration right) {
        if (months(left) != 0 || months(right) != 0) {
            throw new GbTimeError("a month has no fixed length; compare exact durations or use dates.between",
                    "duration");
        }
        return Long.compare(seconds(left), seconds(right));
    }

    public static long totalSeconds(GbDuration d) {
        if (months(d) != 0) {
            throw new GbTimeError("a month has no fixed length; total_seconds requires an exact duration",
                    "duration");
        }
        return seconds(d);
    }

    /** Dot fields: components as stored, plus total_seconds. */
    public static long field(GbDuration d, String name) {
        return switch (name) {
            case "years" -> d.years();
            case "months" -> d.months();
            case "weeks" -> d.weeks();
            case "days" -> d.days();
            case "hours" -> d.hours();
            case "minutes" -> d.minutes();
            case "seconds" -> d.seconds();
            case "total_seconds" -> totalSeconds(d);
            default -> throw new GbTimeError("duration has no field '" + name + "'", "duration");
        };
    }

    public static GbDuration negate(GbDuration d) {
        return new GbDuration(-d.years(), -d.months(), -d.weeks(), -d.days(), -d.hours(), -d.minutes(),
                -d.seconds());
    }
}
