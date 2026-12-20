package org.gbasic.migration.examples.datetime_cookbook;

import java.util.List;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.stdlib.Dates;
import org.gbasic.migration.stdlib.Schedule;

import static org.gbasic.migration.runtime.GbDuration.exactSeconds;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Example10AppointmentSlots {
    private Example10AppointmentSlots() {}

    public static void main(String[] args) {
        var calendar = Dates.calendar(record("hours", record("open", "9:00", "close", "17:00")));
        var monday = GbDateTime.parseCivil("2026-08-17");
        var grid = Schedule.slots(monday, record("length", exactSeconds(1200), "gap", exactSeconds(600),
                "breaks", List.of(record("at", "12:00", "length", exactSeconds(3600)))), calendar);

        print(grid.size() + " bookable slots on " + format(monday) + ":");
        for (var slot : grid) {
            print("  " + format(slot.get("starts")) + " .. " + format(slot.get("ends")));
        }
    }
}
