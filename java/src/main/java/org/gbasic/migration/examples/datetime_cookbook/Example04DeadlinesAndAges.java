package org.gbasic.migration.examples.datetime_cookbook;

import java.math.BigDecimal;
import java.math.MathContext;

import org.gbasic.migration.runtime.GbCalendar;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Dates;

import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbDurations.literal;

/** examples/datetime_cookbook/04_deadlines_and_ages.bas */
public final class Example04DeadlinesAndAges {
    private Example04DeadlinesAndAges() {}

    public static void main(String[] args) {
        var a = parseDate("2026-03-14 08:30:00");
        var b = parseDate("2026-03-15 10:00:00");
        GbPrint.print("exact gap    : " + GbPrint.format(GbCalendar.between(b, a)));
        GbPrint.print("backwards    : " + GbPrint.format(GbCalendar.between(a, b)));

        var today = parseDate("2026-08-17");
        var deadline = parseDate("2026-09-30");
        var gap = GbCalendar.between(deadline, today);
        var daysLeft = BigDecimal.valueOf(gap.totalSeconds())
                .divide(BigDecimal.valueOf(literal("1 day").totalSeconds()), MathContext.DECIMAL128);
        GbPrint.print("days left    : " + GbPrint.format(daysLeft));
        GbPrint.print("same, direct : " + GbPrint.format(Dates.between(today, deadline, "days")));

        var born = parseDate("1990-06-15");
        GbPrint.print("age in years : " + GbPrint.format(Dates.between(born, today, "years")));
        GbPrint.print("age in months: " + GbPrint.format(Dates.between(born, today, "months")));

        var jan31 = parseDate("2026-01-31");
        var feb28 = parseDate("2026-02-28");
        GbPrint.print("Jan31->Feb28 : " + GbPrint.format(Dates.between(jan31, feb28, "months")) + " month(s)");
    }
}
