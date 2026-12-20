package org.gbasic.migration.runtime;

import org.gbasic.migration.runtime.GbDateTime.Precision;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbCalendar.*;
import static org.junit.jupiter.api.Assertions.*;

class GbCalendarTest {
    private static String refusal(Runnable r) {
        return GbTimeError.trap(r);
    }

    @Test
    void dateReadsEveryPrecisionItIsWrittenAt() {
        assertEquals(Precision.YEAR, parseDate("2026").precision());
        assertEquals(Precision.MONTH, parseDate("2026-03").precision());
        assertEquals(Precision.DAY, parseDate("2026-03-15").precision());
        assertEquals("2026-03-15 09", parseDate("2026-03-15 09").toString());
        assertEquals("2026-03-15 09:30", parseDate("2026-03-15T09:30").toString());
        assertEquals("2026-03-15 09:30:45", parseDate("2026-03-15 09:30:45").toString());
        assertEquals("2026-03-15 00:00:00", parseDateTime("2026-03-15").toString());
        assertEquals("2026-03-15", parseDate("2026-03-15").toString(), "a bare date's -15 is not an offset");
    }

    @Test
    void malformedTextGetsTheGenericSentence() {
        for (String bad : new String[] {"", "26", "2026/03", "2026-3", "2026-03/15", "2026-03-15X09",
            "2026-03-15 9", "2026-03-15 09-30", "2026-03-15 09:30-4", "2026-03-15 09:30:45:00",
            "2026-03-15 09:30:4", "x".repeat(64), "2026-03-07T14:05:09+2", "2026-03-07T14:05:09+0a:00",
            "2026-03-07T14:05:09+12:60", "2026-03-07T14:05:09+24", "2026-03-07Z"}) {
            assertEquals("date modifier expects an ISO-like date string", refusal(() -> parseDate(bad)), bad);
        }
        assertEquals("datetime modifier expects an ISO-like date-time string", refusal(() -> parseDateTime("x")));
        assertEquals("date modifier expects an ISO-like date string", refusal(() -> parseDate(null)));
    }

    @Test
    void calendarFaultsNameTheirCause() {
        assertEquals("`2026-02-30` is not a real date -- February 2026 has 28 days",
                refusal(() -> parseDate("2026-02-30")));
        assertEquals("`2025-02-29` is not a real date -- 2025 was not a leap year, so February 2025 has 28 days",
                refusal(() -> parseDate("2025-02-29")));
        assertEquals("`2026-13` is not a real date -- a month is 1 to 12, not 13", refusal(() -> parseDate("2026-13")));
        assertEquals("`2026-00-10` is not a real date -- a month is 1 to 12, not 0",
                refusal(() -> parseDate("2026-00-10")));
        assertEquals("`2026-04-00` is not a real date -- a day of the month is 1 or more, not 0",
                refusal(() -> parseDate("2026-04-00")));
        assertEquals("`2026-04-31` is not a real date -- April 2026 has 30 days", refusal(() -> parseDate("2026-04-31")));
        assertEquals("`2026-04-01 24` is not a real date -- an hour is 0 to 23, not 24",
                refusal(() -> parseDate("2026-04-01 24")));
        assertEquals("`2026-04-01 23:60` is not a real date -- a minute is 0 to 59, not 60",
                refusal(() -> parseDate("2026-04-01 23:60")));
        assertEquals("`2026-04-01 23:59:60` is not a real date-time -- a second is 0 to 59, not 60",
                refusal(() -> parseDateTime("2026-04-01 23:59:60")));
        assertEquals("2024-02-29", parseDate("2024-02-29").toString());
        String longText = "2026-02-30" + " ".repeat(50);
        assertEquals("date modifier expects an ISO-like date string", refusal(() -> parseDate(longText)));
    }

    @Test
    void offsetsConvertToUtcAndZIsANoOp() {
        assertEquals("2026-03-07 12:05:09", parseDateTime("2026-03-07T14:05:09+02:00").toString());
        assertEquals("2026-03-07 19:05:09", parseDateTime("2026-03-07T14:05:09-05:00").toString());
        assertEquals("2026-03-07 14:05:09", parseDateTime("2026-03-07T14:05:09z").toString());
        assertEquals("2026-03-07 13:35", parseDate("2026-03-07T14:05+0030").toString());
        assertEquals("2026-03-07 14:05:09", parseDate("2026-03-07T14:05:09-00:00").toString());
    }

    @Test
    void timeReadsHourMinuteSecond() {
        assertEquals("14", parseTime("14").toString());
        assertEquals("14:05", parseTime("14:05").toString());
        assertEquals("14:05:09", parseTime("14:05:09").toString());
        assertTrue(parseTime("14").timeOnly());
        for (String bad : new String[] {"1", "1x", "14-05", "14:5", "14:05-09", "14:05:9", "14:05:09Z"}) {
            assertEquals("time modifier expects an ISO-like time string", refusal(() -> parseTime(bad)), bad);
        }
        assertEquals("time modifier expects an ISO-like time string", refusal(() -> parseTime(null)));
        assertEquals("`24:00` is not a real time -- an hour is 0 to 23, not 24", refusal(() -> parseTime("24:00")));
        assertEquals("`10:60` is not a real time -- a minute is 0 to 59, not 60", refusal(() -> parseTime("10:60")));
        assertEquals("`10:00:61` is not a real time -- a second is 0 to 59, not 61",
                refusal(() -> parseTime("10:00:61")));
    }

    @Test
    void lensesTruncateAndRefuseWhatTheyCannotSee() {
        GbDateTime d = parseDate("2026-03-15 09:30:45");
        assertEquals("2026", lens(d, Precision.YEAR).toString());
        assertEquals("2026-03", lens(d, Precision.MONTH).toString());
        assertEquals("2026-03-15", lens(d, Precision.DAY).toString());
        assertEquals("2026-03-15 09", lens(d, Precision.HOUR).toString());
        assertEquals("2026-03-15 09:30", lens(d, Precision.MINUTE).toString());
        assertEquals(d, lens(d, Precision.SECOND));
        GbDateTime t = parseTime("14:05:09");
        assertEquals("14:05", lens(t, Precision.MINUTE).toString());
        assertEquals("month lens cannot be applied to a time-only value", refusal(() -> lens(t, Precision.MONTH)));
        assertEquals("hour lens requires sufficient date/time precision",
                refusal(() -> lens(parseDate("2026-03-15"), Precision.HOUR)));
        assertTrue(equalThrough(parseDate("2026-03-15"), d, Precision.DAY));
        assertFalse(equalThrough(parseDate("2026-03-16"), d, Precision.DAY));
    }

    @Test
    void exactComparisonOrdersFieldsThenPrecision() {
        GbDateTime day = parseDate("2026-01-01");
        GbDateTime stamp = parseDate("2026-01-01 00:00:00");
        assertEquals(-1, compare(day, stamp));
        assertEquals(1, compare(stamp, day));
        assertEquals(0, compare(day, parseDate("2026-01-01")));
        assertEquals(1, compare(parseDate("2026-01-02"), stamp));
        assertEquals(-1, compare(day, parseTime("00")), "dated sorts before time-only");
        assertEquals(1, compare(parseTime("00"), day));
        assertEquals(-1, compare(parseTime("09"), parseTime("10")));
        assertEquals(-1, compare(parseTime("10"), parseTime("10:00")));
    }

    @Test
    void arithmeticClampsThenAddsExactParts() {
        GbDateTime jan31 = parseDate("2026-01-31");
        assertEquals("2026-02-28", plus(jan31, GbDurations.literal("1 month")).toString());
        assertEquals("2025-12-31", minus(jan31, GbDurations.literal("1 month")).toString());
        assertEquals("2026-01-31 01:00:00", plus(jan31, GbDurations.literal("1 hour")).toString());
        assertEquals("1 day 1 hour 30 minutes", between(parseDate("2026-03-15 10:00:00"),
                parseDate("2026-03-14 08:30:00")).toString());
        assertEquals("1 hour", between(parseTime("11"), parseTime("10")).toString());
        assertEquals("cannot subtract a time-only value and a date",
                refusal(() -> between(parseTime("11"), jan31)));
    }

    @Test
    void fieldsFollowThePrecisionRule() {
        GbDateTime d = parseDate("2026-03-15 09:30:45");
        assertEquals(2026L, field(d, "year"));
        assertEquals("Sunday", field(d, "dayname"));
        assertEquals("9 hours 30 minutes 45 seconds", field(d, "time").toString());
        GbDateTime year = parseDate("2026");
        for (String name : new String[] {"month", "day", "hour", "minute", "second", "weekday", "dayname",
            "day_of_year", "time"}) {
            assertSame(Missing.UNKNOWN, field(year, name), name);
        }
        assertEquals("year", field(year, "precision"));
        GbDateTime minute = parseDate("2026-03-15 09:30");
        assertEquals(30L, field(minute, "minute"));
        assertSame(Missing.UNKNOWN, field(minute, "second"));
        GbDateTime t = parseTime("14:05:09");
        assertSame(Missing.UNKNOWN, field(t, "year"));
        assertSame(Missing.UNKNOWN, field(t, "month"));
        assertSame(Missing.UNKNOWN, field(t, "weekday"));
        assertEquals(14L, field(t, "hour"));
        assertEquals("datetime has no field 'nope'", refusal(() -> field(d, "nope")));
        assertEquals(366L, field(parseDate("2024-12-31"), "day_of_year"));
        assertEquals(1L, field(parseDate("2026-03-16"), "weekday"));
    }

    @Test
    void timeErrorCarriesCodeAndDomain() {
        GbTimeError error = new GbTimeError("m", "datetime");
        assertEquals(1003, error.code());
        assertEquals("datetime", error.domain());
        assertEquals("", GbTimeError.trap(() -> { }));
    }
}
