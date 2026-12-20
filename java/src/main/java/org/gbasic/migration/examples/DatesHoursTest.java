package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.stdlib.Dates;

import static org.gbasic.migration.examples.DateExampleCheck.check;
import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbDurations.literal;

/** examples/dates_hours_test.bas */
public final class DatesHoursTest {
    private DatesHoursTest() {}

    public static void main(String[] args) {
        var hours = Map.of("open", "9:00", "close", "17:00");
        var cal = Dates.calendar(Map.of("hours", hours));
        var mon13 = parseDate("2026-08-17 13:00:00");
        var mon15 = parseDate("2026-08-17 15:00:00");
        var mon09 = parseDate("2026-08-17 09:00:00");
        var mon10 = parseDate("2026-08-17 10:00:00");
        var oneHour = literal("1 hour");
        var fourHours = literal("4 hours");
        var eightHours = literal("8 hours");

        check("4h from 13:00 = close  ", Dates.addBusinessHours(mon13, fourHours, cal), "2026-08-17 17:00:00");
        check("4h from 15:00 spans    ", Dates.addBusinessHours(mon15, fourHours, cal), "2026-08-18 11:00:00");
        check("8h = one full day      ", Dates.addBusinessHours(mon09, eightHours, cal), "2026-08-17 17:00:00");
        check("8h from 10:00          ", Dates.addBusinessHours(mon10, eightHours, cal), "2026-08-18 10:00:00");

        var early = parseDate("2026-08-17 06:00:00");
        check("early start -> open+1h ", Dates.addBusinessHours(early, oneHour, cal), "2026-08-17 10:00:00");
        var sat = parseDate("2026-08-15 11:00:00");
        check("weekend start -> Monday", Dates.addBusinessHours(sat, oneHour, cal), "2026-08-17 10:00:00");
        check("zero clamps to open    ", Dates.addBusinessHours(sat, literal("0 hours"), cal), "2026-08-17 09:00:00");

        var fri16 = parseDate("2026-08-14 16:00:00");
        check("Fri 16:00 + 4h = Mon 12", Dates.addBusinessHours(fri16, fourHours, cal), "2026-08-17 12:00:00");
        var xmas = parseDate("2026-12-25");
        var hcal = Dates.calendar(Map.of("holidays", List.of(xmas), "hours", hours));
        var eve = parseDate("2026-12-24 15:00:00");
        check("holiday+weekend paused ", Dates.addBusinessHours(eve, fourHours, hcal), "2026-12-28 11:00:00");
        check("Mon 10:00 - 2h = Fri 16", Dates.addBusinessHours(mon10, literal("2 hours").negate(), cal),
                "2026-08-14 16:00:00");

        var tue11 = parseDate("2026-08-18 11:00:00");
        check("13->17 same day        ", Dates.businessHoursBetween(mon13, mon13.plus(fourHours), cal), "4 hours");
        check("15:00 -> Tue 11:00     ", Dates.businessHoursBetween(mon15, tue11, cal), "4 hours");
        var mon11 = parseDate("2026-08-17 11:00:00");
        var fri15 = parseDate("2026-08-14 15:00:00");
        check("across the weekend     ", Dates.businessHoursBetween(fri15, mon11, cal), "4 hours");
        check("same instant = zero    ", Dates.businessHoursBetween(mon13, mon13, cal), "0 seconds");
        check("signed when reversed   ", Dates.businessHoursBetween(mon11, fri15, cal), "-4 hours");
        var satStart = parseDate("2026-08-15 08:00:00");
        check("weekend start counts 0 ", Dates.businessHoursBetween(satStart, mon13, cal), "4 hours");

        var a = parseDate("2026-08-17 10:30:00");
        boolean lawHolds = true;
        for (GbDuration n : List.of(oneHour, fourHours, literal("90 minutes"), literal("20 hours"))) {
            var got = Dates.businessHoursBetween(a, Dates.addBusinessHours(a, n, cal), cal);
            if (!got.sameLength(n)) {
                lawHolds = false;
            }
        }
        check("between(a, add(a,n))=n ", lawHolds, true);

        check("10:00 is working time  ", Dates.isBusinessTime(mon10, cal), true);
        check("open instant counts    ", Dates.isBusinessTime(mon09, cal), true);
        var atClose = parseDate("2026-08-17 17:00:00");
        check("close instant does not ", Dates.isBusinessTime(atClose, cal), false);
        check("Saturday does not      ", Dates.isBusinessTime(sat, cal), false);
    }
}
