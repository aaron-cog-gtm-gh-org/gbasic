package org.gbasic.migration.examples.datetime_cookbook;

import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbTimeError;

import static org.gbasic.migration.runtime.GbDurations.add;
import static org.gbasic.migration.runtime.GbDurations.compare;
import static org.gbasic.migration.runtime.GbDurations.divide;
import static org.gbasic.migration.runtime.GbDurations.equal;
import static org.gbasic.migration.runtime.GbDurations.field;
import static org.gbasic.migration.runtime.GbDurations.literal;
import static org.gbasic.migration.runtime.GbDurations.multiply;
import static org.gbasic.migration.runtime.GbDurations.subtract;

/** examples/datetime_cookbook/03_duration_algebra.bas: exact and calendar parts, never blurred. */
public final class Example03DurationAlgebra {
    private Example03DurationAlgebra() {}

    private static String s(Object value) {
        return GbPrint.format(value);
    }

    public static void main(String[] args) {
        GbPrint.print("1h + 30m        = " + s(add(literal("1 hour"), literal("30 minutes"))));
        GbPrint.print("2h - 30m        = " + s(subtract(literal("2 hours"), literal("30 minutes"))));
        GbPrint.print("45m * 4         = " + s(multiply(literal("45 minutes"), 4)));
        GbPrint.print("1 day / 2       = " + s(divide(literal("1 day"), 2)));
        GbPrint.print("signed          = " + s(subtract(literal("30 minutes"), literal("2 hours"))));

        GbPrint.print("");
        GbPrint.print("90m > 1h        : " + s(compare(literal("90 minutes"), literal("1 hour")) > 0));
        GbPrint.print("25h > 1 day     : " + s(compare(literal("25 hours"), literal("1 day")) > 0));
        GbPrint.print("90m = 1h30m     : " + s(equal(literal("90 minutes"), literal("1 hour 30 minutes"))));
        GbPrint.print("1 week = 7 days : " + s(equal(literal("1 week"), literal("7 days"))));
        GbPrint.print("1 month = 30d   : " + s(equal(literal("1 month"), literal("30 days"))));

        String message = GbTimeError.trap(() -> compare(literal("1 month"), literal("30 days")));
        GbPrint.print("");
        GbPrint.print("refused: " + message);

        GbDuration t = literal("1 hour 30 minutes");
        GbPrint.print("total_seconds   = " + s(field(t, "total_seconds")));
        GbDuration mth = literal("1 month");
        message = GbTimeError.trap(() -> field(mth, "total_seconds"));
        GbPrint.print("refused: " + message);
    }
}
