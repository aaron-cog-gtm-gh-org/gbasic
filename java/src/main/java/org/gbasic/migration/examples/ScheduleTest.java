package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Dates;
import org.gbasic.migration.stdlib.Schedule;

import static org.gbasic.migration.runtime.GbDuration.exactSeconds;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbValues.record;

public final class ScheduleTest {
    private ScheduleTest() {}

    public static void main(String[] args) {
        run(System.out);
    }

    static void run(PrintStream out) {
        var calendar = Dates.calendar(record("hours", record("open", "9:00", "close", "17:00")));
        var monday = GbDateTime.parseCivil("2026-08-17");
        var sessions = List.of(record("name", "Opening", "length", exactSeconds(5400)),
                record("name", "Workshop", "length", exactSeconds(7200)),
                record("name", "Panel", "length", exactSeconds(2700)),
                record("name", "QA", "length", exactSeconds(5400)),
                record("name", "Monster", "length", exactSeconds(36000)),
                record("name", "Closing", "length", exactSeconds(3600)));
        var plan = record("gap", exactSeconds(900),
                "breaks", List.of(record("at", "12:00", "length", exactSeconds(3600), "name", "Lunch")),
                "sessions", sessions);
        var days = Dates.series(record("every", "business day"),
                record("from", monday, "count", GbNumber.integer(3)), calendar);
        var result = Schedule.layout(plan, days, calendar);
        @SuppressWarnings("unchecked")
        var placed = (List<Map<String, Object>>) result.get("scheduled");
        var unplaced = (List<?>) result.get("unplaced");

        check(out, "5 placed              ", placed.size(), 5);
        check(out, "1 unplaced            ", unplaced.size(), 1);
        check(out, "unplaced by name      ", unplaced.get(0), "Monster");
        check(out, "opening at open       ", placed.get(0).get("starts"), "2026-08-17 09:00:00");
        check(out, "workshop bumped past lunch", placed.get(1).get("starts"), "2026-08-17 13:00:00");
        check(out, "QA rolls to day 2     ", placed.get(3).get("day"), 2);
        check(out, "QA at day-2 open      ", placed.get(3).get("starts"), "2026-08-18 09:00:00");
        check(out, "order survives rollover", placed.get(4).get("name"), "Closing");
        check(out, "closing after QA + gap", placed.get(4).get("starts"), "2026-08-18 10:45:00");

        var properties = sessionProperties(placed, sessions);
        check(out, "every span = its length", properties.spans(), true);
        check(out, "everything inside hours", properties.inside(), true);
        check(out, "nothing overlaps lunch ", properties.lunchFree(), true);

        var length = exactSeconds(1200);
        var grid = Schedule.slots(monday, record("length", length, "gap", exactSeconds(600),
                "breaks", List.of(record("at", "12:00", "length", exactSeconds(3600)))), calendar);
        check(out, "14 slots in the day   ", grid.size(), 14);
        check(out, "first at open         ", grid.get(0).get("starts"), "2026-08-17 09:00:00");
        check(out, "afternoon resumes 13:00", grid.get(6).get("starts"), "2026-08-17 13:00:00");
        check(out, "last ends before close", grid.get(13).get("ends"), "2026-08-17 16:50:00");
        check(out, "every slot exactly 20m", slotSpans(grid, length), true);
    }

    static GbNumber check(PrintStream out, String label, Object got, Object want) {
        String gotText = format(got);
        String wantText = format(want);
        GbPrint.print(out, gotText.equals(wantText) ? "ok " + label
                : "MISMATCH " + label + ": got " + gotText + " want " + wantText);
        return GbNumber.integer(0);
    }

    record Properties(boolean spans, boolean inside, boolean lunchFree) {}

    static Properties sessionProperties(List<? extends Map<String, Object>> placed,
                                        List<? extends Map<String, Object>> sessions) {
        boolean spans = true;
        boolean inside = true;
        boolean lunchFree = true;
        for (var session : placed) {
            GbDuration wanted = exactSeconds(0);
            for (var planned : sessions) {
                if (planned.get("name").equals(session.get("name"))) wanted = (GbDuration) planned.get("length");
            }
            var start = (GbDateTime) session.get("starts");
            var end = (GbDateTime) session.get("ends");
            if (!end.subtract(start).sameLength(wanted)) spans = false;
            var day = start.lens(GbDateTime.Precision.DAY);
            if (start.compareTo(Dates.at(day, "9:00")) < 0 || end.compareTo(Dates.at(day, "17:00")) > 0) {
                inside = false;
            }
            if (start.compareTo(Dates.at(day, "13:00")) < 0 && end.compareTo(Dates.at(day, "12:00")) > 0) {
                lunchFree = false;
            }
        }
        return new Properties(spans, inside, lunchFree);
    }

    static boolean slotSpans(List<? extends Map<String, Object>> slots, GbDuration length) {
        boolean exact = true;
        for (var slot : slots) {
            var start = (GbDateTime) slot.get("starts");
            var end = (GbDateTime) slot.get("ends");
            if (!end.subtract(start).sameLength(length)) exact = false;
        }
        return exact;
    }
}
