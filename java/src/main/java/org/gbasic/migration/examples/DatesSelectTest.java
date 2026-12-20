package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbCalendar;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.stdlib.Dates;

import static org.gbasic.migration.examples.DateExampleCheck.check;
import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbDurations.literal;

/** examples/dates_select_test.bas */
public final class DatesSelectTest {
    private DatesSelectTest() {}

    public static void main(String[] args) {
        var cal = Dates.calendar(Map.of());
        var aug = parseDate("2026-08-17");
        var thirdThursday = Map.of("nth", 3, "weekday", "thursday", "within", "month");

        check("3rd Thursday          ", Dates.select(thirdThursday, aug, cal), "2026-08-20");
        check("last Wednesday        ", Dates.select(Map.of("nth", "last", "weekday", "wednesday", "within", "month"),
                aug, cal), "2026-08-26");
        check("nth -1 = last         ", Dates.select(Map.of("nth", -1, "weekday", "wednesday", "within", "month"),
                aug, cal), "2026-08-26");
        check("5th Tuesday -> unknown", Dates.select(Map.of("nth", 5, "weekday", "tuesday", "within", "month"),
                aug, cal) == Missing.UNKNOWN, true);
        check("1st Monday of quarter ", Dates.select(Map.of("nth", 1, "weekday", "monday", "within", "quarter"),
                aug, cal), "2026-07-06");
        check("1st Friday of year    ", Dates.select(Map.of("nth", 1, "weekday", "friday", "within", "year"),
                aug, cal), "2026-01-02");
        var wed = parseDate("2026-08-19");
        check("last bday of ISO week ", Dates.select(Map.of("nth", -1, "kind", "business", "within", "week"),
                wed, cal), "2026-08-21");

        check("1st Tue after the 15th", Dates.select(Map.of("nth", 1, "weekday", "tuesday", "after", Map.of("day", 15)),
                aug, cal), "2026-08-18");
        var xmas = parseDate("2026-12-25");
        var hcal = Dates.calendar(Map.of("holidays", List.of(xmas)));
        var mon28 = parseDate("2026-12-28");
        check("1st bday before a date", Dates.select(Map.of("nth", 1, "kind", "business", "before", mon28),
                mon28, hcal), "2026-12-24");
        check("on_or_after includes  ", Dates.select(Map.of("nth", 1, "weekday", "monday", "on_or_after", aug),
                aug, cal), "2026-08-17");
        check("after excludes        ", Dates.select(Map.of("weekday", "monday", "after", aug), aug, cal), "2026-08-24");
        check("bare spec = next-after", Dates.select(Map.of("weekday", "friday"), aug, cal), "2026-08-21");

        var oct = parseDate("2026-10-15");
        check("roll modified stays in month",
                Dates.select(Map.of("nth", 1, "day", 31, "within", "month", "roll", "modified"), oct, cal), "2026-10-30");
        check("roll forward crosses  ",
                Dates.select(Map.of("nth", 1, "day", 31, "within", "month", "roll", "forward"), oct, cal), "2026-11-02");

        var thu20 = parseDate("2026-08-20");
        var thu13 = parseDate("2026-08-13");
        var sat = parseDate("2026-08-15");
        check("matches 3rd Thursday  ", Dates.matches(thu20, thirdThursday, cal), true);
        check("2nd Thursday does not ", Dates.matches(thu13, thirdThursday, cal), false);
        check("matches kind business ", Dates.matches(sat, Map.of("kind", "business"), cal), false);

        var jan1 = parseDate("2026-01-01");
        var jun30 = parseDate("2026-06-30");
        var firstHalf = Map.of("from", jan1, "through", jun30);
        var nthThursday = Map.of("nth", 3, "weekday", "thursday");
        var board = Map.of("every", "month", "when", nthThursday, "at", "14:00");
        var meetings = Dates.series(board, firstHalf, cal);
        check("6 meetings Jan-Jun    ", meetings.size(), 6);
        check("first stamped 14:00   ", meetings.get(0), "2026-01-15 14:00:00");
        boolean allGood = true;
        for (var m : meetings) {
            if (!Dates.matches(m, thirdThursday, cal)) {
                allGood = false;
            }
        }
        check("every one matches rule", allGood, true);

        var mar19 = parseDate("2026-03-19");
        var xrule = Map.of("every", "month", "when", nthThursday, "except", List.of(mar19));
        var trimmed = Dates.series(xrule, firstHalf, cal);
        check("except leaves a gap   ", trimmed.size(), 5);

        var feb13 = parseDate("2026-02-13");
        var pcal = Dates.calendar(Map.of("holidays", List.of(feb13)));
        var payday1 = parseDate("2026-01-02");
        var paydays = Dates.series(Map.of("every", literal("2 weeks"), "roll", "backward"),
                Map.of("from", payday1, "count", 6), pcal);
        check("26 biweekly? 6 asked  ", paydays.size(), 6);
        check("holiday payday rolled ", paydays.get(3), "2026-02-12");
        check("others unmoved        ", paydays.get(4), "2026-02-27");
        boolean clean = true;
        for (var p : paydays) {
            if (!Dates.isBusinessDay(p, pcal)) {
                clean = false;
            }
        }
        check("no payday on off-day  ", clean, true);

        var jan31 = parseDate("2026-01-31");
        var ends = Dates.series(Map.of("every", "month"), Map.of("from", jan31, "count", 4), cal);
        check("no cumulative drift   ", ends.get(2), "2026-03-31");
        check("clamps where it must  ", ends.get(1), "2026-02-28");

        var weekdays = Map.of("weekday", List.of("monday", "wednesday", "friday"));
        var standup = Map.of("every", "week", "when", weekdays);
        var stand = Dates.series(standup, Map.of("from", aug, "count", 6), cal);
        check("MWF: six standups     ", stand.size(), 6);
        check("MWF starts Monday     ", stand.get(0), "2026-08-17");
        check("MWF wraps to next week", stand.get(3), "2026-08-24");
        check("MWF all match rule    ", standupsMatch(stand, weekdays, cal), true);

        var dec31b = parseDate("2026-12-31");
        var mid = Dates.series(Map.of("every", "month", "when", Map.of("day", 15, "month", List.of(1, 7))),
                Map.of("from", jan1, "through", dec31b), cal);
        check("BYMONTH: two hits      ", mid.size(), 2);
        check("BYMONTH: Jan 15        ", mid.get(0), "2026-01-15");
        check("BYMONTH: Jul 15        ", mid.get(1), "2026-07-15");
        check("month as number        ", Dates.matches(mid.get(1), Map.of("day", 15, "month", 7), cal), true);

        var wed23 = parseDate("2026-12-23");
        var run = Dates.series(Map.of("every", "business day"), Map.of("from", wed23, "count", 3), hcal);
        check("bday steps skip hol   ", run.get(2), "2026-12-28");

        var everyField = Map.ofEntries(
                Map.entry("weekday", List.of("monday")), Map.entry("day", 5), Map.entry("month", 1),
                Map.entry("kind", "business"), Map.entry("except", List.of(parseDate("2026-01-12"))),
                Map.entry("nth", 1), Map.entry("within", "month"),
                Map.entry("after", jan1), Map.entry("on_or_after", jan1),
                Map.entry("before", dec31b), Map.entry("on_or_before", dec31b),
                Map.entry("roll", "forward"), Map.entry("at", "09:00"), Map.entry("every", "month"),
                Map.entry("when", Map.of("nth", 1, "weekday", List.of("monday"))));
        checkProbe("every spec field legal", () -> Dates.matches(parseDate("2026-01-05"), everyField, cal));
        checkProbe("every calendar field  ", () -> Dates.calendar(Map.of(
                "weekend", List.of("saturday"), "holidays", List.of(parseDate("2026-07-04")),
                "observe", "nearest", "hours", Map.of("open", "09:00", "close", "17:00"))));
    }

    static boolean standupsMatch(List<GbDateTime> dates, Map<?, ?> rule, Map<?, ?> calendar) {
        boolean allMatch = true;
        for (var date : dates) {
            int day = GbCalendar.weekday(date);
            if (day != 1 && day != 3 && day != 5) {
                allMatch = false;
            }
            if (!Dates.matches(date, rule, calendar)) {
                allMatch = false;
            }
        }
        return allMatch;
    }

    static void checkProbe(String label, Runnable probe) {
        String outcome = "accepted";
        try {
            probe.run();
        } catch (IllegalArgumentException error) {
            outcome = "refused: " + error.getMessage();
        }
        check(label, outcome, "accepted");
    }
}
