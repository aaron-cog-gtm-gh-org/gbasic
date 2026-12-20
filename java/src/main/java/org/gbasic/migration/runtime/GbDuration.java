package org.gbasic.migration.runtime;

import java.util.StringJoiner;

/** Authored components, not an implicit conversion of months to fixed seconds. */
public record GbDuration(int years, int months, int weeks, int days, int hours, int minutes, int seconds) {
    private static final String[] UNITS = {"year", "month", "week", "day", "hour", "minute", "second"};
    private static final long SECONDS_PER_DAY = 86400;

    public static GbDuration exactSeconds(long seconds) {
        return fromTotals(0, seconds);
    }

    private static GbDuration fromTotals(long months, long seconds) {
        long rest = seconds % SECONDS_PER_DAY;
        return new GbDuration((int) (months / 12), (int) (months % 12), 0,
                (int) (seconds / SECONDS_PER_DAY), (int) (rest / 3600),
                (int) (rest % 3600 / 60), (int) (rest % 60));
    }

    public long calendarMonths() {
        return 12L * years + months;
    }

    private long exactPart() {
        return 604800L * weeks + SECONDS_PER_DAY * days + 3600L * hours + 60L * minutes + seconds;
    }

    public boolean isZero() {
        return calendarMonths() == 0 && exactPart() == 0;
    }

    public GbDuration scale(long factor) {
        return fromTotals(calendarMonths() * factor, exactPart() * factor);
    }

    public long totalSeconds() {
        if (years != 0 || months != 0) {
            throw new ArithmeticException("a month has no fixed length; total_seconds requires an exact duration");
        }
        return 604800L * weeks + 86400L * days + 3600L * hours + 60L * minutes + seconds;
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
