package org.gbasic.migration.examples.datetime_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Dates;
import org.gbasic.migration.stdlib.Schedule;

import static org.gbasic.migration.runtime.GbDuration.exactSeconds;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example09ConventionLayout {
    private Example09ConventionLayout() {}

    public static void main(String[] args) {
        var calendar = Dates.calendar(record("hours", record("open", "9:00", "close", "17:00")));
        var monday = GbDateTime.parseCivil("2026-08-17");
        var days = Dates.series(record("every", "business day"),
                record("from", monday, "count", GbNumber.integer(3)), calendar);
        var plan = record("gap", exactSeconds(900),
                "breaks", List.of(record("at", "12:00", "length", exactSeconds(3600), "name", "Lunch")),
                "sessions", List.of(record("name", "Opening keynote", "length", exactSeconds(5400)),
                        record("name", "Workshop A", "length", exactSeconds(7200)),
                        record("name", "Panel", "length", exactSeconds(2700)),
                        record("name", "Deep dive", "length", exactSeconds(5400)),
                        record("name", "All-day marathon", "length", exactSeconds(36000)),
                        record("name", "Closing", "length", exactSeconds(3600))));

        var result = Schedule.layout(plan, days, calendar);
        for (Object item : (List<?>) result.get("scheduled")) {
            var session = (Map<?, ?>) item;
            print("day " + format(session.get("day")) + "  " + format(session.get("starts")) + " .. "
                    + format(session.get("ends")) + "  " + format(session.get("name")));
        }
        for (Object name : (List<?>) result.get("unplaced")) {
            print("UNPLACED: " + format(name) + " (fits in no working day)");
        }
    }
}
