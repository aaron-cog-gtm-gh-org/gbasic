package org.gbasic.migration.examples.datetime_cookbook;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDateTime.Precision;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;

import static org.gbasic.migration.runtime.GbCalendar.field;
import static org.gbasic.migration.runtime.GbCalendar.lens;
import static org.gbasic.migration.runtime.GbCalendar.parseDate;

/** examples/datetime_cookbook/02_components.bas: dot fields extract, lenses truncate. */
public final class Example02Components {
    private Example02Components() {}

    private static String f(GbDateTime dt, String name) {
        return GbPrint.format(field(dt, name));
    }

    public static void main(String[] args) {
        GbDateTime d = parseDate("2026-03-15 09:30:45");

        GbPrint.print("year " + f(d, "year") + ", month " + f(d, "month") + ", day " + f(d, "day"));
        GbPrint.print("clock " + f(d, "hour") + ":" + f(d, "minute") + ":" + f(d, "second"));

        GbPrint.print("weekday " + f(d, "weekday") + " (" + f(d, "dayname") + ")");
        GbPrint.print("is a workday: " + GbPrint.format((Long) field(d, "weekday") <= 5));
        GbPrint.print("day of year : " + f(d, "day_of_year"));

        GbPrint.print("time of day : " + f(d, "time"));

        GbDateTime m = lens(d, Precision.MONTH);
        GbPrint.print("");
        GbPrint.print("month value      : " + GbPrint.format(m) + "  (precision " + f(m, "precision") + ")");
        GbPrint.print("its .day is known: " + GbPrint.format(field(m, "day") != Missing.UNKNOWN));
    }
}
