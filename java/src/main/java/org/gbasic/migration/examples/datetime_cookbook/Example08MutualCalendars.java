package org.gbasic.migration.examples.datetime_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Dates;

import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbText.concat;

/** examples/datetime_cookbook/08_mutual_calendars.bas: intersect availability through calendar constraints. */
public final class Example08MutualCalendars {
    private Example08MutualCalendars() {}

    public static void main(String[] args) {
        var xmas = parseDate("2026-12-25");
        var alice = Dates.calendar(Map.of("holidays", List.of(xmas),
                "hours", Map.of("open", "9:00", "close", "17:00")));
        var bob = Dates.calendar(Map.of("weekend", List.of("friday", "saturday", "sunday"),
                "hours", Map.of("open", "10:00", "close", "16:30")));

        var both = Dates.merge(List.of(alice, bob));
        var hours = (Map<?, ?>) both.get("hours");
        GbPrint.print(concat("merged weekend : ", both.get("weekend")));
        GbPrint.print(concat("merged window  : ", hours.get("open"), " to ", hours.get("close")));

        var wed = parseDate("2026-12-23");
        var day = Dates.nextBusinessDay(wed, both);
        GbPrint.print(concat("mutual day     : ", day));
        GbPrint.print(concat("works for Alice: ", Dates.isBusinessDay(day, alice)));
        GbPrint.print(concat("works for Bob  : ", Dates.isBusinessDay(day, bob)));

        GbPrint.print("");
        for (var d : Dates.series(Map.of("every", "business day"), Map.of("from", wed, "count", 4), both)) {
            GbPrint.print(concat("slot day: ", d, " (", Dates.dayname(d), ")"));
        }
    }
}
