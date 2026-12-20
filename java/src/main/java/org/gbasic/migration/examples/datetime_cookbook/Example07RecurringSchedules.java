package org.gbasic.migration.examples.datetime_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Dates;

import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbDurations.literal;
import static org.gbasic.migration.runtime.GbText.concat;

/** examples/datetime_cookbook/07_recurring_schedules.bas: period selection and anchor-based repetition. */
public final class Example07RecurringSchedules {
    private Example07RecurringSchedules() {}

    public static void main(String[] args) {
        var cal = Dates.calendar(Map.of());
        var jan1 = parseDate("2026-01-01");
        var jun30 = parseDate("2026-06-30");

        var board = Map.of("every", "month", "when", Map.of("nth", 3, "weekday", "thursday"), "at", "14:00");
        for (var m : Dates.series(board, Map.of("from", jan1, "through", jun30), cal)) {
            GbPrint.print(concat("board: ", m));
        }

        var feb13 = parseDate("2026-02-13");
        var pcal = Dates.calendar(Map.of("holidays", List.of(feb13)));
        var payday1 = parseDate("2026-01-02");
        GbPrint.print("");
        for (var p : Dates.series(Map.of("every", literal("2 weeks"), "roll", "backward"),
                Map.of("from", payday1, "count", 6), pcal)) {
            GbPrint.print(concat("pay:   ", p));
        }

        var mon17 = parseDate("2026-08-17");
        var standup = Map.of("every", "week",
                "when", Map.of("weekday", List.of("monday", "wednesday", "friday")), "at", "9:15");
        GbPrint.print("");
        for (var s : Dates.series(standup, Map.of("from", mon17, "count", 5), cal)) {
            GbPrint.print(concat("standup: ", s));
        }

        var jan31 = parseDate("2026-01-31");
        GbPrint.print("");
        for (var b : Dates.series(Map.of("every", "month"), Map.of("from", jan31, "count", 4), cal)) {
            GbPrint.print(concat("bill:  ", b));
        }
    }
}
