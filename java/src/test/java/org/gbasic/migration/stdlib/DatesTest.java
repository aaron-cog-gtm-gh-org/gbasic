package org.gbasic.migration.stdlib;

import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbDateTime.Precision.SECOND;
import static org.gbasic.migration.runtime.GbDateTime.parseCivil;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class DatesTest {
    @Test
    void civilDayDifferenceAcrossNonLeapFebruary() {
        assertEquals(1, Dates.daysBetween("2100-02-28", "2100-03-01"));
    }

    private static final Map<String, Object> CAL = Dates.calendar(Map.of());
    private static final Map<String, Object> HOURS = Dates.calendar(Map.of("hours", hours("09:00:00", "17:00:00")));
    private static final List<String> ALL_WEEK = List.of("Monday", "Tuesday", "Wednesday", "Thursday",
            "Friday", "Saturday", "Sunday");

    // stdlib/dates.bas:30-157
    @Test
    void dateV01LeapDayAndAllAssignmentModifiers() {
        GbDateTime leap = parseCivil("2024-02-29 13:00:00");
        assertEquals("Thursday", Dates.dayname(leap));
        assertSame(UNKNOWN, Dates.dayname(parseCivil("2024-02")));
        assertEquals(2, Dates.daysBetween(leap, "2024-03-02"));
        assertEquals(-2, Dates.daysBetween("2024-03-02", leap));
        assertEquals(1, Dates.daysBetween("2024-03-01T00:15:00+01:00", "2024-03-01"));
        assertEquals(parseCivil("2024-02-01"), Dates.startOfMonth(leap));
        assertEquals(parseCivil("2024-02-29"), Dates.endOfMonth(leap));
        List<Function<Object, GbDateTime>> next = List.of(Dates::nextMonday, Dates::nextTuesday,
                Dates::nextWednesday, Dates::nextThursday, Dates::nextFriday, Dates::nextSaturday, Dates::nextSunday);
        List<Function<Object, GbDateTime>> previous = List.of(Dates::previousMonday, Dates::previousTuesday,
                Dates::previousWednesday, Dates::previousThursday, Dates::previousFriday,
                Dates::previousSaturday, Dates::previousSunday);
        assertEquals(dates("2024-03-04", "2024-03-05", "2024-03-06", "2024-03-07", "2024-03-01", "2024-03-02",
                "2024-03-03"), next.stream().map(fn -> fn.apply(leap)).toList());
        assertEquals(dates("2024-02-26", "2024-02-27", "2024-02-28", "2024-02-22", "2024-02-23", "2024-02-24",
                "2024-02-25"), previous.stream().map(fn -> fn.apply(leap)).toList());
        assertThrows(IllegalArgumentException.class, () -> Dates.startOfMonth("not a date"));
        assertThrows(IllegalArgumentException.class, () -> Dates.startOfMonth(parseCivil("2024-02")));
        assertThrows(IllegalArgumentException.class, () -> Dates.endOfMonth(GbDateTime.time(LocalTime.NOON, SECOND)));
    }

    // stdlib/dates.bas:181-277; examples/dates_calendar_test.bas:19-32
    @Test
    void dateV02DefaultsCustomKeysAndInvalidCalendars() {
        assertEquals(Map.of("weekend", List.of("saturday", "sunday"), "holidays", List.of()), CAL);
        Map<String, Object> custom = Dates.calendar(Map.of("weekend", List.of("FRIDAY"), "holidays",
                dates("2026-08-17 12:00:00"), "hours", Map.of("open", "08:00", "close", "16:00", "other", 42)));
        assertEquals(Map.of("weekend", List.of("friday"), "holidays", dates("2026-08-17"),
                "hours", hours("08:00", "16:00")), custom);
        assertFalse(Dates.isBusinessDay("2026-08-14", custom));
        assertFalse(Dates.isBusinessDay("2026-08-17", custom));
        assertTrue(Dates.isBusinessDay("2026-08-18", custom));
        message("dates.calendar: spec must be a record", () -> Dates.calendar("weekday"));
        message("dates.calendar: unknown spec field 'holidayz' -- the vocabulary is weekend, holidays, observe, hours",
                () -> Dates.calendar(Map.of("holidayz", List.of())));
        message("dates: observe must be nearest or forward", () -> Dates.calendar(Map.of("observe", "backward")));
    }

    // stdlib/dates.bas:216-261
    @Test
    void dateV03ObservationOrderingTiesAndNoSlots() {
        List<GbDateTime> holidays = dates("2026-01-03", "2026-01-04");
        assertEquals(dates("2026-01-03", "2026-01-04", "2026-01-02", "2026-01-05"),
                Dates.calendar(Map.of("holidays", holidays, "observe", "nearest")).get("holidays"));
        assertEquals(dates("2026-01-03", "2026-01-04", "2026-01-05", "2026-01-06"),
                Dates.calendar(Map.of("holidays", holidays, "observe", "forward")).get("holidays"));
        assertEquals(dates("2026-01-03", "2026-01-04"), Dates.calendar(Map.of(
                "holidays", List.of(holidays.get(0)), "weekend", List.of("saturday"), "observe", "nearest")).get("holidays"));
        assertEquals(holidays, Dates.calendar(Map.of("holidays", holidays, "weekend", ALL_WEEK,
                "observe", "nearest")).get("holidays"));
        List<GbDateTime> weekdayOnly = dates("2026-01-05");
        assertEquals(weekdayOnly,
                Dates.calendar(Map.of("holidays", weekdayOnly, "observe", "nearest")).get("holidays"));
    }

    // stdlib/dates.bas:268-336
    @Test
    void dateV04AdjacentDaysSignedCountsAndExhaustion() {
        String friday = "2026-08-14";
        String saturday = "2026-08-15";
        String monday = "2026-08-17";
        assertEquals(parseCivil(monday), Dates.nextBusinessDay(friday, CAL));
        assertEquals(parseCivil(friday), Dates.previousBusinessDay(monday, CAL));
        assertEquals(parseCivil(monday), Dates.addBusinessDays(friday, 1, CAL));
        assertEquals(parseCivil(friday), Dates.addBusinessDays(monday, -1, CAL));
        assertEquals(parseCivil(saturday), Dates.addBusinessDays(saturday, 0, CAL));
        assertEquals(parseCivil(monday), Dates.addBusinessDays(friday, 1.5, CAL));
        assertEquals(parseCivil("2026-08-13"), Dates.addBusinessDays(saturday, -1.5, CAL));
        assertEquals(1, Dates.businessDaysBetween(friday, monday, CAL));
        assertEquals(-1, Dates.businessDaysBetween(monday, friday, CAL));
        assertEquals(0, Dates.businessDaysBetween(saturday, saturday, CAL));
        Map<String, Object> empty = Dates.calendar(Map.of("weekend", ALL_WEEK));
        message("dates: no business day within 10 years; is the calendar empty?",
                () -> Dates.nextBusinessDay(friday, empty));
    }

    // stdlib/dates.bas:176-179,344-380
    @Test
    void dateV05MergeUnionAndEmptyIntersection() {
        assertEquals(Map.of("weekend", List.of(), "holidays", List.of()), Dates.merge(List.of()));
        List<GbDateTime> holidays = dates("2026-08-17");
        Map<String, Object> morning = Dates.calendar(Map.of("weekend", List.of("Friday"),
                "holidays", holidays, "hours", hours("09:00", "12:00")));
        Map<String, Object> afternoon = Dates.calendar(Map.of("weekend", List.of("Friday", "Sunday"),
                "holidays", holidays, "hours", hours("13:00", "16:00")));
        assertEquals(Map.of("weekend", List.of("friday", "sunday"), "holidays", holidays,
                "hours", hours("13:00", "12:00")), Dates.merge(List.of(morning, afternoon)));
        assertEquals(hours("13:00", "12:00"), Dates.merge(List.of(afternoon, morning)).get("hours"));
        assertEquals(hours("13:00", "16:00"), Dates.merge(List.of(afternoon, Dates.calendar(Map.of(
                "hours", hours("13:00:59", "16:00:01"))))).get("hours"));
        assertFalse(Dates.isBusinessTime(parseCivil("2026-08-18 13:00:00"), Dates.merge(List.of(morning, afternoon))));
    }

    // stdlib/dates.bas:388-409
    @Test
    void dateV06CalendarDifferenceClampsAndKeepsSign() {
        assertEquals(28, Dates.between("2026-01-31", "2026-02-28", "days").doubleValue());
        assertEquals(1, Dates.between("2026-01-31", "2026-02-28", "months").doubleValue());
        assertEquals(-1, Dates.between("2026-02-28", "2026-01-31", "months").doubleValue());
        assertEquals(0, Dates.between("2026-01-31", "2026-02-27", "months").doubleValue());
        assertEquals(1, Dates.between("2024-02-29", "2025-02-28", "years").doubleValue());
        message("dates.between: unit must be days, months, or years",
                () -> Dates.between("2026-01-31", "2026-02-28", "weeks"));
    }

    // stdlib/dates.bas:424-588,635-691
    @Test
    void dateV07CandidateFieldsOrdinalScopesAndValidation() {
        String day = "2026-08-17";
        assertTrue(Dates.matches(day, Map.of("weekday", List.of("Tuesday", "MONDAY"), "day", 17,
                "month", List.of(8, 9), "kind", "business"), CAL));
        assertTrue(Dates.matches(day, Map.of("weekday", "Monday", "month", GbNumber.integer(8),
                "nth", 3, "within", "month"), CAL));
        assertTrue(Dates.matches(day, Map.of("weekday", "Monday", "nth", 1, "within", "week"), CAL));
        assertTrue(Dates.matches("2026-09-28", Map.of("weekday", "Monday", "nth", "last", "within", "quarter"), CAL));
        assertTrue(Dates.matches("2026-12-28", Map.of("weekday", "Monday", "nth", "any string", "within", "year"), CAL));
        assertTrue(Dates.matches(day, Map.of("kind", "any other value", "within", "unvalidated without nth"), CAL));
        for (Map<String, ?> spec : List.<Map<String, ?>>of(Map.of("except", dates("2026-08-17 01:00:00")),
                Map.of("nth", 1), Map.of("nth", -1), Map.of("weekday", "Tuesday"), Map.of("day", 16),
                Map.of("month", List.of(9)), Map.of("month", 9), Map.of("weekday", List.of()))) {
            assertFalse(Dates.matches(day, spec, CAL), () -> "unexpected match for " + spec);
        }
        assertFalse(Dates.matches(day, Map.of("kind", "business"),
                Dates.calendar(Map.of("holidays", dates(day)))));
        message("dates.matches: spec must be a record", () -> Dates.matches(day, List.of(), CAL));
        message("dates.matches (when:): spec must be a record",
                () -> Dates.matches(day, Map.of("when", List.of()), CAL));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> Dates.matches(day, Map.of("when", Map.of("typo", true)), CAL)).getMessage()
                .startsWith("dates.matches (when:): unknown spec field 'typo'"));
    }

    // stdlib/dates.bas:461-479,593-599,635-772
    @Test
    void dateV08InclusiveExclusiveBoundsTimeAndSelectorErrors() {
        String day = "2026-08-17";
        Map<String, Integer> component = Map.of("day", 17);
        assertFalse(Dates.matches(day, Map.of("after", component), CAL));
        assertFalse(Dates.matches(day, Map.of("before", component), CAL));
        assertTrue(Dates.matches(day, Map.of("on_or_after", component, "on_or_before", component), CAL));
        assertFalse(Dates.matches(day, Map.of("on_or_after", Map.of("day", 18)), CAL));
        assertFalse(Dates.matches(day, Map.of("on_or_before", Map.of("day", 16)), CAL));
        assertEquals(parseCivil(day), Dates.select(Map.of("on_or_after", component, "before", component), day, CAL));
        assertEquals(parseCivil(day), Dates.select(Map.of("on_or_before", component), day, CAL));
        assertEquals(parseCivil("2026-08-18"), Dates.select(Map.of(), day, CAL));
        assertEquals(parseCivil("2026-08-18"), Dates.select(Map.of("after", component), day, CAL));
        assertEquals(parseCivil("2026-08-16"), Dates.select(Map.of("before", day), day, CAL));
        assertSame(UNKNOWN, Dates.select(Map.of("nth", 5, "weekday", "Tuesday"), "2026-02-10", CAL));
        assertSame(UNKNOWN, Dates.select(Map.of("nth", 0), day, CAL));
        message("dates.select: nth must be positive when searching from an anchor",
                () -> Dates.select(Map.of("nth", -1, "after", component), day, CAL));
        message("dates.select: nth is required with within (or use after/before)",
                () -> Dates.select(Map.of("within", "year"), day, CAL));
        message("dates: within must be week, month, quarter, or year",
                () -> Dates.select(Map.of("within", "decade", "nth", 1), day, CAL));
        assertEquals(parseCivil(day), Dates.at(day, "00:00"));
        assertEquals(parseCivil(day + " 14:30:05"), Dates.at(day, "14:30:05"));
        assertEquals(parseCivil(day + " 02:00:00"), Dates.at(day, exactHours(2)));
        assertThrows(IllegalArgumentException.class, () -> Dates.at(day, ":30"));
        assertThrows(IllegalArgumentException.class, () -> Dates.at(day, "14"));
        assertThrows(IllegalArgumentException.class, () -> Dates.at(day, "01:00:00.5"));
        assertThrows(IllegalArgumentException.class, () -> Dates.at(day, 123));
    }

    // stdlib/dates.bas:461-478
    @Test
    void atSumsClockOffsetsBeforeRounding() {
        assertEquals(parseCivil("2026-08-17 09:00:04"),
                Dates.at("2026-08-17", "2500000000000.001:-150000000000000:32400.4"));
    }

    // stdlib/dates.bas:470
    @Test
    void atPreservesWholeSecondToleranceAndDiagnosticFormatting() {
        assertEquals(parseCivil("2026-08-17"), Dates.at("2026-08-17", "0:0:0.000000001"));
        var suffix = " seconds, and a duration holds whole seconds; round the seconds first, such as (1 second) * round(n)";
        message("that duration would be 1e-05" + suffix, () -> Dates.at("2026-08-17", "0:0:0.00001"));
        message("that duration would be 9.223372037e+18" + suffix,
                () -> Dates.at("2026-08-17", "0:0:9223372036854775808"));
    }

    // stdlib/dates.bas:176-179,366-370
    @Test
    void mergeComparesExactClockMinutes() {
        var first = Dates.calendar(Map.of("hours", hours("2500000000000.001:-150000000000000", "10:00")));
        var second = Dates.calendar(Map.of("hours", hours("0:0.061", "10:00")));
        assertEquals(hours("0:0.061", "10:00"), Dates.merge(List.of(first, second)).get("hours"));
    }

    // stdlib/dates.bas:601-633,726-772
    @Test
    void dateV09RollDirectionsMonthCrossingAndUnmetSelection() {
        String sunday = "2026-08-30";
        assertEquals(parseCivil("2026-08-31"), Dates.select(Map.of("day", 30, "on_or_after", sunday,
                "roll", "forward"), sunday, CAL));
        assertEquals(parseCivil("2026-08-28"), Dates.select(Map.of("day", 30, "on_or_after", sunday,
                "roll", "backward"), sunday, CAL));
        assertEquals(parseCivil("2026-08-31"), Dates.select(Map.of("day", 30, "on_or_after", sunday,
                "roll", "modified"), sunday, CAL));
        assertEquals(parseCivil("2026-05-29 14:30:00"), Dates.select(Map.of("on_or_after", "2026-05-31",
                "roll", "modified", "at", "14:30"), sunday, CAL));
        assertEquals(parseCivil("2026-08-31"), Dates.select(Map.of("on_or_after", "2026-08-31",
                "roll", "invalid"), sunday, CAL));
        message("dates: roll must be forward, backward, or modified",
                () -> Dates.select(Map.of("on_or_after", sunday, "roll", "invalid"), sunday, CAL));
        assertSame(UNKNOWN, Dates.select(Map.of("day", 32, "on_or_after", sunday), sunday, CAL));
    }

    // stdlib/dates.bas:774-797,830-845,894-928
    @Test
    void dateV10SteppingSeriesAnchorsAndTermination() {
        String start = "2026-01-31";
        Map<String, Object> three = Map.of("from", start, "count", 3);
        List<GbDateTime> clamped = dates(start, "2026-02-28", "2026-03-31");
        assertEquals(clamped, Dates.series(Map.of("every", "month"), three, CAL));
        assertEquals(clamped, Dates.series(Map.of("every", month()), three, CAL));
        assertEquals(dates(start, "2026-02-07"),
                Dates.series(Map.of("every", "week"), Map.of("from", start, "through", "2026-02-07"), CAL));
        assertEquals(dates(start, "2026-02-02", "2026-02-03"),
                Dates.series(Map.of("every", "day", "except", dates("2026-02-01")), three, CAL));
        assertEquals(dates(start, "2026-04-30"), Dates.series(Map.of("every", "quarter"), limit(start, 2), CAL));
        assertEquals(dates(start, "2027-01-31"), Dates.series(Map.of("every", "year"), limit(start, 2), CAL));
        assertEquals(dates("2026-08-17", "2026-08-18"), Dates.series(Map.of("every", "business day"),
                limit("2026-08-15", 2), CAL));
        assertEquals(dates("2026-08-14", "2026-08-17"), Dates.series(Map.of("every", "business day"),
                limit("2026-08-14", 2), CAL));
        assertEquals(List.of(), Dates.series(Map.of("every", "day"),
                Map.of("from", start, "through", "2026-01-30"), CAL));
        assertEquals(dates(start), Dates.series(Map.of("every", "day"),
                Map.of("from", start, "through", start, "count", 0), CAL));
        assertEquals(dates(start), Dates.series(Map.of("every", "invalid"), limit(start, 1), CAL));
        message("dates.series: bounds need through: or count:",
                () -> Dates.series(Map.of("every", "day"), Map.of("from", start), CAL));
        message("dates.series: spec needs every: (or when: with every:)",
                () -> Dates.series(Map.of(), three, CAL));
        message("dates.series: every cannot be zero",
                () -> Dates.series(Map.of("every", GbDuration.exactSeconds(0)), three, CAL));
        message("dates.series: every must be a duration or one of day, week, month, quarter, year, business day",
                () -> Dates.series(Map.of("every", "invalid"), three, CAL));
        assertEquals(10_000, Dates.series(Map.of("every", exactHours(-24)),
                Map.of("from", start, "through", start), CAL).size());
    }

    // stdlib/dates.bas:804-893
    @Test
    void dateV11PeriodSeriesScopesAndNonMutatingSubrule() {
        Map<String, Object> weekdays = new LinkedHashMap<>(Map.of("weekday", List.of("Monday", "Wednesday", "Friday"),
                "within", "year"));
        assertEquals(dates("2026-08-19", "2026-08-24"), Dates.series(Map.of("every", "week", "when", weekdays,
                "except", dates("2026-08-21")), Map.of("from", "2026-08-18", "through", "2026-08-24"), CAL));
        assertEquals("year", weekdays.get("within"));
        assertEquals(dates("2026-09-25 14:30:00"), Dates.series(Map.of("every", "month",
                "when", Map.of("weekday", "Friday", "nth", "last"), "at", "14:30"),
                Map.of("from", "2026-08-31", "through", "2026-10-01"), CAL));
        assertEquals(List.of(), Dates.series(Map.of("every", "month", "when", Map.of("weekday", "Tuesday", "nth", 5)),
                Map.of("from", "2026-02-01", "through", "2026-02-28"), CAL));
        Map<String, Object> firstMonday = Map.of("weekday", "Monday", "nth", 1);
        assertEquals(dates("2026-01-05", "2026-04-06"), Dates.series(Map.of("every", "quarter", "when", firstMonday),
                limit("2026-01-01", 2), CAL));
        assertEquals(dates("2026-01-05", "2027-01-04"), Dates.series(Map.of("every", "year", "when", firstMonday),
                limit("2026-01-01", 2), CAL));
        assertEquals(List.of(), Dates.series(Map.of("every", "month", "when", Map.of("day", 32)),
                limit("2026-01-01", 1), CAL));
        for (Map<String, ?> invalid : List.of(Map.of("when", firstMonday),
                Map.of("when", firstMonday, "every", "day"))) {
            message("dates.series: when: needs every: week, month, quarter, or year",
                    () -> Dates.series(invalid, limit("2026-01-01", 2), CAL));
        }
    }

    // stdlib/dates.bas:946-1062
    @Test
    void dateV12WorkingTimeWindowsAndSignedArithmetic() {
        GbDateTime friday = parseCivil("2026-08-14 16:00:00");
        GbDateTime monday = parseCivil("2026-08-17 10:00:00");
        GbDateTime open = parseCivil("2026-08-17 09:00:00");
        GbDateTime close = parseCivil("2026-08-17 17:00:00");
        GbDateTime saturday = parseCivil("2026-08-15 10:00:00");
        GbDateTime sunday = parseCivil("2026-08-16 10:00:00");
        assertEquals(parseCivil("2026-08-14 17:00:00"), Dates.addBusinessHours(friday, exactHours(1), HOURS));
        assertEquals(monday, Dates.addBusinessHours(friday, exactHours(2), HOURS));
        assertEquals(open, Dates.addBusinessHours(monday, exactHours(-1), HOURS));
        assertEquals(friday, Dates.addBusinessHours(monday, exactHours(-2), HOURS));
        assertEquals(open, Dates.addBusinessHours(saturday, exactHours(0), HOURS));
        assertTrue(Dates.isBusinessTime(open, HOURS));
        assertFalse(Dates.isBusinessTime(close, HOURS));
        assertFalse(Dates.isBusinessTime(saturday, HOURS));
        assertEquals(exactHours(2), Dates.businessHoursBetween(friday, monday, HOURS));
        assertEquals(exactHours(-2), Dates.businessHoursBetween(monday, friday, HOURS));
        assertEquals(exactHours(0), Dates.businessHoursBetween(saturday, sunday, HOURS));
    }

    // stdlib/dates.bas:946-1062
    @Test
    void dateV13HoursRefusalsAndIterationCaps() {
        GbDateTime open = parseCivil("2026-08-17 09:00:00");
        String noHours = "dates: business-hours arithmetic needs a calendar with hours: { open:, close: }";
        message(noHours, () -> Dates.addBusinessHours(open, exactHours(1), CAL));
        message(noHours, () -> Dates.isBusinessTime(open, CAL));
        message(noHours, () -> Dates.businessHoursBetween(open, open, CAL));
        message("dates: business-hours arithmetic needs an exact duration; a month has no fixed length",
                () -> Dates.addBusinessHours(open, month(), HOURS));
        assertEquals(parseCivil("2026-08-17 10:00:00"), Dates.addBusinessHours(
                parseCivil("2026-08-17 08:00:00"), exactHours(1), HOURS));
        assertEquals(parseCivil("2026-08-17 16:00:00"), Dates.addBusinessHours(
                parseCivil("2026-08-17 18:00:00"), exactHours(-1), HOURS));
        assertEquals(parseCivil("2026-08-14 16:00:00"), Dates.addBusinessHours(open, exactHours(-1), HOURS));
        Map<String, Object> allHours = Dates.calendar(Map.of("weekend", List.of(), "hours", hours("09:00", "10:00")));
        for (int direction : new int[]{1, -1}) {
            message("dates: business-hours arithmetic exceeded 10000 working days",
                    () -> Dates.addBusinessHours(open, exactHours(direction * 10001), allHours));
        }
        assertEquals(exactHours(10_000), Dates.businessHoursBetween(open, parseCivil("2054-08-18 09:00:00"), allHours));
    }

    private static Map<String, String> hours(String open, String close) {
        return Map.of("open", open, "close", close);
    }

    private static Map<String, Object> limit(String from, int count) {
        return Map.of("from", from, "count", count);
    }

    private static List<GbDateTime> dates(String... values) {
        return java.util.Arrays.stream(values).map(GbDateTime::parseCivil).toList();
    }

    private static GbDuration exactHours(long hours) {
        return GbDuration.exactSeconds(hours * 3600);
    }

    private static GbDuration month() {
        return new GbDuration(0, 1, 0, 0, 0, 0, 0);
    }

    private static void message(String expected, Runnable action) {
        assertEquals(expected, assertThrows(IllegalArgumentException.class, action::run).getMessage());
    }
}
