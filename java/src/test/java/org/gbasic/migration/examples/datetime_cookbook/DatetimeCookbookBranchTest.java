package org.gbasic.migration.examples.datetime_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbZones;
import org.gbasic.migration.stdlib.Dates;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbDurations.literal;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatetimeCookbookBranchTest {
    private static final Map<String, Object> CALENDAR = Dates.calendar(Map.of());

    // 06_date_expressions.bas:20-38; stdlib/dates.bas:635-771
    @Test
    void d06V03DirectionalOrdinalRefusalMissAndFalsePredicate() {
        var anchor = parseDate("2026-08-17");
        assertRefusal("dates.select: nth must be positive when searching from an anchor",
                () -> Dates.select(Map.of("nth", "last", "after", anchor), anchor, CALENDAR));
        assertSame(UNKNOWN, Dates.select(Map.of("nth", 5, "weekday", "tuesday", "within", "month"), anchor, CALENDAR));
        assertFalse(Dates.matches(parseDate("2026-08-27"),
                Map.of("nth", 3, "weekday", "thursday", "within", "month"), CALENDAR));
    }

    // 07_recurring_schedules.bas:16-20; stdlib/dates.bas:859-877
    @Test
    void d07V01BoardSeriesIncludesOccurrenceOnThroughDate() {
        var board = Map.of("every", "month", "when", Map.of("nth", 3, "weekday", "thursday"), "at", "14:00");
        var jan1 = parseDate("2026-01-01");
        assertEquals(List.of(parseDate("2026-01-15 14:00:00")), Dates.series(board,
                Map.of("from", jan1, "through", parseDate("2026-01-15")), CALENDAR));
        assertEquals(List.of(), Dates.series(board, Map.of("from", jan1, "through", parseDate("2026-01-14")), CALENDAR));
    }

    // 07_recurring_schedules.bas:18,29,38,46; stdlib/dates.bas:830-844,897-904
    @Test
    void d07V05MissingBoundsAndZeroIntervalRefuse() {
        var jan1 = parseDate("2026-01-01");
        assertRefusal("dates.series: bounds need through: or count:",
                () -> Dates.series(Map.of("every", "month"), Map.of("from", jan1), CALENDAR));
        assertRefusal("dates.series: every cannot be zero",
                () -> Dates.series(Map.of("every", literal("0 seconds")), Map.of("from", jan1, "count", 1), CALENDAR));
    }

    // 08_mutual_calendars.bas:12-25; stdlib/dates.bas:268-277,344-379
    @Test
    void d08V01V03CalendarConstraintsSurviveMergeAndEmptyIntersectionsAreAllowed() {
        var christmas = parseDate("2026-12-25");
        var alice = Dates.calendar(Map.of("holidays", List.of(christmas), "hours", hours("9:00", "17:00")));
        var bob = Dates.calendar(Map.of("weekend", List.of("friday", "saturday", "sunday"),
                "hours", hours("10:00", "16:30")));
        var both = Dates.merge(List.of(alice, bob));
        assertEquals(List.of(christmas), both.get("holidays"));
        for (var calendar : List.of(alice, bob, both)) {
            assertFalse(Dates.isBusinessDay(christmas, calendar));
        }
        assertEquals(Map.of("weekend", List.of(), "holidays", List.of()), Dates.merge(List.of()));
        var early = Dates.calendar(Map.of("hours", hours("9:00", "10:00")));
        var late = Dates.calendar(Map.of("hours", hours("11:00", "12:00")));
        assertEquals(hours("11:00", "10:00"), Dates.merge(List.of(early, late)).get("hours"));
    }

    // 11_timezones_at_the_edges.bas:35-43; docs/reference.md:9108-9118
    @Test
    void d11V02V03DstResolutionKeepsBothInstantsAndUsesCompatibleDefault() {
        String zone = "America/New_York";
        var gap = parseDate("2026-03-08 02:30:00");
        var fold = parseDate("2026-11-01 01:30:00");
        var gapEarlier = parseDate("2026-03-08 06:30:00");
        var gapLater = parseDate("2026-03-08 07:30:00");
        var foldEarlier = parseDate("2026-11-01 05:30:00");
        var foldLater = parseDate("2026-11-01 06:30:00");
        assertEquals(new GbZones.Resolution("nonexistent", gapLater, gapEarlier, gapLater), GbZones.resolve(gap, zone));
        assertEquals(new GbZones.Resolution("ambiguous", foldEarlier, foldEarlier, foldLater), GbZones.resolve(fold, zone));
        assertEquals(gapLater, GbZones.fromZone(gap, zone));
        assertEquals(foldEarlier, GbZones.fromZone(fold, zone));
        assertRefusal("from_zone requires a time of day (hour precision or finer); an all-day value has no instant",
                () -> GbZones.fromZone(parseDate("2026-03-08"), zone));
    }

    // 12_sla_clocks.bas:3-7,19-28; stdlib/dates.bas:1003-1011,1034-1061
    @Test
    void d12V03BudgetEndingAtCloseDoesNotRollToTheNextDay() {
        var cal = Dates.calendar(Map.of("hours", hours("9:00", "17:00")));
        var opened = parseDate("2026-08-17 13:00:00");
        var budget = literal("4 hours");
        var deadline = Dates.addBusinessHours(opened, budget, cal);
        assertEquals(parseDate("2026-08-17 17:00:00"), deadline);
        assertEquals(budget, Dates.businessHoursBetween(opened, deadline, cal));
    }

    // 12_sla_clocks.bas:19-21; stdlib/dates.bas:946-950,997-1001
    @Test
    void d12V04BusinessHoursRefuseCalendarMonthsAndMissingHours() {
        var opened = parseDate("2026-08-17 13:00:00");
        var cal = Dates.calendar(Map.of("hours", hours("9:00", "17:00")));
        assertRefusal("dates: business-hours arithmetic needs an exact duration; a month has no fixed length",
                () -> Dates.addBusinessHours(opened, literal("1 month"), cal));
        assertRefusal("dates: business-hours arithmetic needs a calendar with hours: { open:, close: }",
                () -> Dates.addBusinessHours(opened, literal("4 hours"), CALENDAR));
    }

    private static Map<String, String> hours(String open, String close) {
        return Map.of("open", open, "close", close);
    }

    private static void assertRefusal(String message, Runnable action) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, action::run).getMessage());
    }
}
