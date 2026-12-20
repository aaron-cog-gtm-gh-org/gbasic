package org.gbasic.migration.examples.datetime_cookbook;

import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbZones;
import org.gbasic.migration.stdlib.Dates;

import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbText.concat;

/** examples/datetime_cookbook/11_timezones_at_the_edges.bas: civil recurrences and timezone conversion. */
public final class Example11TimezonesAtTheEdges {
    private static final String CHICAGO = "America/Chicago";
    private static final String NEW_YORK = "America/New_York";

    private Example11TimezonesAtTheEdges() {}

    public static void main(String[] args) {
        var cal = Dates.calendar(Map.of());
        var rule = Map.of("every", "month", "when", Map.of("nth", 3, "weekday", "thursday"), "at", "14:00");
        var sep1 = parseDate("2026-09-01");
        var dec31 = parseDate("2026-12-31");

        GbPrint.print("Board meets every 3rd Thursday, 14:00 America/Chicago:");
        for (var m : Dates.series(rule, Map.of("from", sep1, "through", dec31), cal)) {
            var utc = GbZones.fromZone(m, CHICAGO);
            GbPrint.print(concat("  ", m, " local = ", utc, "Z = ", GbZones.toZone(utc, "Europe/Berlin"), " Berlin"));
        }

        GbPrint.print("");
        var offOct = parseDate("2026-10-15 12:00:00");
        var offNov = parseDate("2026-11-15 12:00:00");
        GbPrint.print(concat("Chicago offset in Oct: ", GbZones.zoneOffset(offOct, CHICAGO)));
        GbPrint.print(concat("Chicago offset in Nov: ", GbZones.zoneOffset(offNov, CHICAGO)));

        GbPrint.print("");
        var gap = GbZones.resolve(parseDate("2026-03-08 02:30:00"), NEW_YORK);
        GbPrint.print(concat("2026-03-08 02:30 New York is ", gap.kind()));
        var fold = GbZones.resolve(parseDate("2026-11-01 01:30:00"), NEW_YORK);
        GbPrint.print(concat("2026-11-01 01:30 New York is ", fold.kind(),
                " (earlier ", fold.earlier(), "Z, later ", fold.later(), "Z)"));
    }
}
