package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.stdlib.Dates;

import static org.gbasic.migration.examples.DateExampleCheck.check;
import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbDurations.literal;

/** examples/dates_calendar_test.bas */
public final class DatesCalendarTest {
    private DatesCalendarTest() {}

    public static void main(String[] args) {
        var cal = Dates.calendar(Map.of());
        var mon = parseDate("2026-08-17");
        var sat = parseDate("2026-08-15");
        check("Monday is business    ", Dates.isBusinessDay(mon, cal), true);
        check("Saturday is not       ", Dates.isBusinessDay(sat, cal), false);

        var xmasStamp = parseDate("2026-12-25 09:30:00");
        var hcal = Dates.calendar(Map.of("holidays", List.of(xmasStamp)));
        var xmas = parseDate("2026-12-25");
        check("holiday normalised    ", Dates.isBusinessDay(xmas, hcal), false);
        var thu = parseDate("2026-12-24");
        check("next skips hol+wkend  ", Dates.nextBusinessDay(thu, hcal), "2026-12-28");
        var mon28 = parseDate("2026-12-28");
        check("previous does too     ", Dates.previousBusinessDay(mon28, hcal), "2026-12-24");

        var fri = parseDate("2026-08-14");
        check("Fri + 1bd = Mon       ", Dates.addBusinessDays(fri, 1, cal), "2026-08-17");
        check("Mon + 5bd = next Mon  ", Dates.addBusinessDays(mon, 5, cal), "2026-08-24");
        check("Mon - 1bd = Fri       ", Dates.addBusinessDays(mon, -1, cal), "2026-08-14");
        check("+0 stays put          ", Dates.addBusinessDays(sat, 0, cal), "2026-08-15");

        var fri21 = parseDate("2026-08-21");
        check("Mon..Fri = 4          ", Dates.businessDaysBetween(mon, fri21, cal), 4);
        var mon24 = parseDate("2026-08-24");
        check("across weekend = 5    ", Dates.businessDaysBetween(mon, mon24, cal), 5);
        check("signed                ", Dates.businessDaysBetween(mon24, mon, cal), -5);
        check("same day = 0          ", Dates.businessDaysBetween(mon, mon, cal), 0);

        var alice = Dates.calendar(Map.of("holidays", List.of(xmas)));
        var bob = Dates.calendar(Map.of("weekend", List.of("friday", "saturday", "sunday")));
        var both = Dates.merge(List.of(alice, bob));
        check("merge law over 14 days", mergeLawHolds(parseDate("2026-12-21"), alice, bob, both), true);

        var a9 = Dates.calendar(Map.of("hours", Map.of("open", "9:00", "close", "17:00")));
        var b10 = Dates.calendar(Map.of("hours", Map.of("open", "10:00", "close", "16:30")));
        var hb = Dates.merge(List.of(a9, b10));
        var hours = (Map<?, ?>) hb.get("hours");
        check("merged open           ", hours.get("open"), "10:00");
        check("merged close          ", hours.get("close"), "16:30");

        var wed = parseDate("2026-12-23");
        var mutual = Dates.nextBusinessDay(wed, both);
        check("first mutual day      ", mutual, "2026-12-24");
        check("mutual works for Alice", Dates.isBusinessDay(mutual, alice), true);
        check("mutual works for Bob  ", Dates.isBusinessDay(mutual, bob), true);

        var july4 = parseDate("2026-07-04");
        var fri3 = parseDate("2026-07-03");
        var mon6 = parseDate("2026-07-06");
        var thu2 = parseDate("2026-07-02");
        var near = Dates.calendar(Map.of("holidays", List.of(july4), "observe", "nearest"));
        check("nearest: Fri observed  ", Dates.isBusinessDay(fri3, near), false);
        check("nearest: Mon works     ", Dates.isBusinessDay(mon6, near), true);
        check("downstream inherits    ", Dates.nextBusinessDay(thu2, near), "2026-07-06");
        var fwd = Dates.calendar(Map.of("holidays", List.of(july4), "observe", "forward"));
        check("forward: Mon observed  ", Dates.isBusinessDay(mon6, fwd), false);
        check("forward: Fri works     ", Dates.isBusinessDay(fri3, fwd), true);
        var plain = Dates.calendar(Map.of("holidays", List.of(july4)));
        check("no observe: unchanged  ", Dates.isBusinessDay(fri3, plain), true);

        var sun16 = parseDate("2026-08-16");
        var nsun = Dates.calendar(Map.of("holidays", List.of(sun16), "observe", "nearest"));
        var mon17 = parseDate("2026-08-17");
        check("Sunday observes Monday ", Dates.isBusinessDay(mon17, nsun), false);
        var sat15 = parseDate("2026-08-15");
        var chain = Dates.calendar(Map.of("holidays", List.of(sat15, sun16), "observe", "forward"));
        var tue18 = parseDate("2026-08-18");
        check("chained: Mon taken     ", Dates.isBusinessDay(mon17, chain), false);
        check("chained: Tue taken too ", Dates.isBusinessDay(tue18, chain), false);
        var wed19 = parseDate("2026-08-19");
        check("chained: Wed survives  ", Dates.isBusinessDay(wed19, chain), true);

        var jan31 = parseDate("2026-01-31");
        var feb28 = parseDate("2026-02-28");
        check("Jan31->Feb28 months   ", Dates.between(jan31, feb28, "months"), 1);
        check("consistency with +    ", jan31.plus(literal("1 month")), feb28);
        var birth = parseDate("1990-06-15");
        var ref = parseDate("2026-08-17");
        check("age in years          ", Dates.between(birth, ref, "years"), 36);
        check("age in months         ", Dates.between(birth, ref, "months"), 434);
        check("days                  ", Dates.between(mon, mon24, "days"), 7);
        check("signed months         ", Dates.between(feb28, jan31, "months"), -1);
    }

    static boolean mergeLawHolds(GbDateTime start, Map<?, ?> alice, Map<?, ?> bob, Map<?, ?> merged) {
        boolean lawHolds = true;
        var d = start;
        var oneDay = literal("1 day");
        for (int i = 1; i <= 14; i++) {
            boolean want = Dates.isBusinessDay(d, alice) && Dates.isBusinessDay(d, bob);
            if (Dates.isBusinessDay(d, merged) != want) {
                lawHolds = false;
            }
            d = d.plus(oneDay);
        }
        return lawHolds;
    }
}
