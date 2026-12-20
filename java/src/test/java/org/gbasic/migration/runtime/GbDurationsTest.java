package org.gbasic.migration.runtime;

import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbDurations.*;
import static org.junit.jupiter.api.Assertions.*;

class GbDurationsTest {
    @Test
    void literalsKeepAuthoredComponents() {
        GbDuration d = literal("1 year 2 months 3 weeks 4 days 5 hours 6 minutes 7 seconds");
        assertEquals(new GbDuration(1, 2, 3, 4, 5, 6, 7), d);
        assertEquals("90 minutes", literal("90 minutes").toString());
        for (String bad : new String[] {"", "1", "1 fortnight", "1 hour 2 hours", "x hour"}) {
            assertThrows(IllegalArgumentException.class, () -> literal(bad), bad);
        }
    }

    @Test
    void totalsAndCanonicalForm() {
        GbDuration d = literal("1 year 2 months 3 weeks 4 days 5 hours 6 minutes 7 seconds");
        assertEquals(14, months(d));
        assertEquals(25 * 86400 + 5 * 3600 + 6 * 60 + 7, seconds(d));
        assertEquals("1 year 2 months 25 days 5 hours 6 minutes 7 seconds", fromTotals(14, seconds(d)).toString());
        assertEquals("-1 year -2 months -1 hour -30 minutes", fromTotals(-14, -5400).toString());
        assertEquals("0 seconds", fromTotals(0, 0).toString());
    }

    @Test
    void algebra() {
        assertEquals("1 hour 30 minutes", add(literal("1 hour"), literal("30 minutes")).toString());
        assertEquals("-1 hour -30 minutes", subtract(literal("30 minutes"), literal("2 hours")).toString());
        assertEquals("3 hours", multiply(literal("45 minutes"), 4).toString());
        assertEquals("12 hours", divide(literal("1 day"), 2).toString());
        assertEquals("1 month 15 days", divide(literal("2 months 30 days"), 2).toString());
        assertEquals("20 minutes", multiply(literal("40 minutes"), 0.5).toString());
        assertEquals("-1 hour", negate(literal("1 hour")).toString());
    }

    @Test
    void scalingRefusals() {
        assertEquals("cannot scale a duration with months or years by a non-integer",
                GbTimeError.trap(() -> multiply(literal("1 month"), 1.5)));
        assertEquals("that duration would be 2.5 seconds, and a duration holds whole seconds; round the seconds"
                + " first, such as (1 second) * round(n)", GbTimeError.trap(() -> divide(literal("5 seconds"), 2)));
        assertEquals("division by zero", GbTimeError.trap(() -> divide(literal("1 hour"), 0)));
    }

    @Test
    void formatG10MatchesPrintf() {
        assertEquals("2.5", formatG10(2.5));
        assertEquals("0", formatG10(0));
        assertEquals("0.3333333333", formatG10(1.0 / 3));
        assertEquals("1e+10", formatG10(1e10));
        assertEquals("1.5e-05", formatG10(0.000015));
        assertEquals("0.0001", formatG10(0.0001));
        assertEquals("-1234567.5", formatG10(-1234567.5));
        assertEquals("inf", formatG10(Double.POSITIVE_INFINITY));
        assertEquals("-inf", formatG10(Double.NEGATIVE_INFINITY));
        assertEquals("nan", formatG10(Double.NaN));
    }

    @Test
    void equalityAndOrdering() {
        assertTrue(equal(literal("1 year"), literal("12 months")));
        assertFalse(equal(literal("1 month"), literal("30 days")));
        assertFalse(equal(literal("1 month"), literal("1 month 1 second")));
        assertTrue(equal(literal("1 hour"), (Object) literal("60 minutes")));
        assertFalse(equal(literal("1 hour"), (Object) "1 hour"));
        assertEquals(1, compare(literal("90 minutes"), literal("1 hour")));
        assertEquals(0, compare(literal("1 week"), literal("7 days")));
        assertEquals(-1, compare(literal("59 minutes"), literal("1 hour")));
        String refusal = "a month has no fixed length; compare exact durations or use dates.between";
        assertEquals(refusal, GbTimeError.trap(() -> compare(literal("1 month"), literal("30 days"))));
        assertEquals(refusal, GbTimeError.trap(() -> compare(literal("30 days"), literal("1 year"))));
    }

    @Test
    void fields() {
        GbDuration d = literal("1 year 2 months 3 weeks 4 days 5 hours 6 minutes 7 seconds");
        String[] names = {"years", "months", "weeks", "days", "hours", "minutes", "seconds"};
        for (int i = 0; i < names.length; i++) {
            assertEquals(i + 1, field(d, names[i]));
        }
        assertEquals(5400, field(literal("1 hour 30 minutes"), "total_seconds"));
        assertEquals(5400, totalSeconds(literal("90 minutes")));
        assertEquals("a month has no fixed length; total_seconds requires an exact duration",
                GbTimeError.trap(() -> field(literal("1 month"), "total_seconds")));
        assertEquals("duration has no field 'nope'", GbTimeError.trap(() -> field(d, "nope")));
    }
}
