package org.gbasic.migration.examples.datetime_cookbook;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbCalendar.minus;
import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbCalendar.plus;
import static org.gbasic.migration.runtime.GbDurations.literal;
import static org.gbasic.migration.runtime.GbDurations.multiply;

/** examples/datetime_cookbook/01_dates_and_durations.bas: precision, durations, the month rule. */
public final class Example01DatesAndDurations {
    private Example01DatesAndDurations() {}

    private static String s(Object value) {
        return GbPrint.format(value);
    }

    public static void main(String[] args) {
        GbDateTime y = parseDate("2026");
        GbDateTime m = parseDate("2026-03");
        GbDateTime d = parseDate("2026-03-15");
        GbDateTime t = parseDate("2026-03-15 09:30");

        GbPrint.print("year value : " + s(y));
        GbPrint.print("month value: " + s(m));
        GbPrint.print("date value : " + s(d));
        GbPrint.print("minute prec: " + s(t));

        GbPrint.print("");
        GbPrint.print("durations  : " + s(literal("90 minutes")) + " / " + s(literal("2 days")) + " / "
                + s(literal("1 hour 20 minutes")));

        GbDateTime jan31 = parseDate("2026-01-31");
        GbPrint.print("");
        GbPrint.print("Jan 31 + 1 month  = " + s(plus(jan31, literal("1 month"))));
        GbPrint.print("Jan 31 + 3 months = " + s(plus(jan31, multiply(literal("1 month"), 3))));
        GbDateTime feb29 = parseDate("2024-02-29");
        GbPrint.print("Feb 29 + 1 year   = " + s(plus(feb29, literal("1 year"))));
        GbPrint.print("back off month-end: " + s(minus(plus(jan31, literal("1 month")), literal("1 day"))));
    }
}
