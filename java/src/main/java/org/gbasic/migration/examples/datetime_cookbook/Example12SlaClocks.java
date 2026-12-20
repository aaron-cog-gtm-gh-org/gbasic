package org.gbasic.migration.examples.datetime_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Dates;

import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbDurations.literal;
import static org.gbasic.migration.runtime.GbText.concat;

/** examples/datetime_cookbook/12_sla_clocks.bas: deadlines and elapsed working time. */
public final class Example12SlaClocks {
    private Example12SlaClocks() {}

    public static void main(String[] args) {
        var hours = Map.of("open", "9:00", "close", "17:00");
        var cal = Dates.calendar(Map.of("hours", hours));
        var budget = literal("4 hours");
        var t1 = parseDate("2026-08-17 09:30:00");
        var t2 = parseDate("2026-08-17 15:00:00");
        var t3 = parseDate("2026-08-14 16:00:00");
        var t4 = parseDate("2026-08-15 11:00:00");
        for (var t : List.of(t1, t2, t3, t4)) {
            var due = Dates.addBusinessHours(t, budget, cal);
            GbPrint.print(concat("in ", t, " (", Dates.dayname(t), ")  ->  due ", due, " (", Dates.dayname(due), ")"));
        }

        var opened = parseDate("2026-08-14 15:00:00");
        var closed = parseDate("2026-08-17 11:00:00");
        GbPrint.print("");
        GbPrint.print(concat("opened Friday 15:00, closed Monday 11:00 = ",
                Dates.businessHoursBetween(opened, closed, cal), " of work time"));

        var xmas = parseDate("2026-12-25");
        var hcal = Dates.calendar(Map.of("holidays", List.of(xmas), "hours", hours));
        var eve = parseDate("2026-12-24 15:00:00");
        GbPrint.print(concat("Christmas Eve 15:00 + 4 business hours = ", Dates.addBusinessHours(eve, budget, hcal)));
    }
}
