package com.citi.cosmos.gbasic.runtime;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Display helpers matching gBASIC {@code string(...)} formatting.
 */
public final class GbFormat {
    private GbFormat() {}

    public static String formatMoneyList(List<GbMoney> items) {
        return "[" + items.stream().map(GbMoney::format).collect(Collectors.joining(",")) + "]";
    }

    public static String formatBool(boolean value) {
        return value ? "true" : "false";
    }

    public static String formatDate(LocalDate date) {
        return date.toString();
    }

    /**
     * Matches gBASIC's C {@code %.15g} / shortest-decimal formatting for binary64 numbers.
     */
    public static String formatDouble(double value) {
        if (value == Math.rint(value) && !Double.isInfinite(value) && Math.abs(value) < 1e15) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }
}
