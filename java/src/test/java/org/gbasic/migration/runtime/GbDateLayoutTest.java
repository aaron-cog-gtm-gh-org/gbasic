package org.gbasic.migration.runtime;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint.Missing;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbDateLayout.*;
import static org.junit.jupiter.api.Assertions.*;

class GbDateLayoutTest {
    private final GbDateTime d = GbCalendar.parseDateTime("2026-03-07 14:05:09");

    @Test
    void rendersEveryToken() {
        assertEquals("2026 26 3 03 Mar March 7 07 Sat Saturday", render(d, "YYYY YY M MM MMM MMMM D DD DDD DDDD"));
        assertEquals("14 14 5 05 9 09", render(d, "h hh m mm s ss"));
        assertEquals("2 02 PM pm PM", render(d, "h hh PM pm AM"), "the hour decides am or pm, the token only its case");
        assertEquals("02 pm", render(d, "hh Pm"), "the second letter decides the case");
        assertEquals("02 AM", render(GbCalendar.parseDateTime("2026-03-07 02:00:00"), "hh aM"));
        assertEquals("é/2026", render(d, "é/YYYY"));
        assertEquals("05", render(GbCalendar.parseDate("2005"), "YY"));
        assertEquals("2026-03-07 00:00:00", render(GbCalendar.parseDate("2026-03-07"), "YYYY-MM-DD hh:mm:ss"));
    }

    @Test
    void refusesUnknownRunsByName() {
        for (String bad : new String[] {"Y", "YYY", "ZZZ", "a", "p", "x", "Business"}) {
            String message = GbTimeError.trap(() -> render(d, bad));
            assertTrue(message.startsWith("`" + bad + "` is not a date layout token"), message);
        }
        String longRun = "Q".repeat(30);
        assertTrue(GbTimeError.trap(() -> render(d, longRun)).startsWith("`" + "Q".repeat(24) + "` is not"));
        assertEquals("`Y` needs a date and this is a time-only value",
                GbTimeError.trap(() -> render(GbCalendar.parseTime("14:05"), "YYYY")));
        assertEquals("`M` needs a date and this is a time-only value",
                GbTimeError.trap(() -> render(GbCalendar.parseTime("14:05"), "MM")));
        assertEquals("`D` needs a date and this is a time-only value",
                GbTimeError.trap(() -> render(GbCalendar.parseTime("14:05"), "D")));
        assertEquals("2:05 pm", render(GbCalendar.parseTime("14:05"), "h:mm pm"));
    }

    @Test
    void modifierArgumentChecks() {
        assertEquals("07/03/2026", string(d, "DD/MM/YYYY"));
        assertEquals("a layout applies to a date or time, and this is number; `{string}` with no argument"
                + " renders any value", GbTimeError.trap(() -> string(42L, "YYYY")));
        assertEquals("`{string}` takes ONE layout -- a list of layouts is for reading, as in `{date \"A\", \"B\"}`",
                GbTimeError.trap(() -> string(d, "YYYY", "MM")));
        assertEquals("`{string}` takes ONE layout -- a list of layouts is for reading, as in `{date \"A\", \"B\"}`",
                GbTimeError.trap(() -> string(d)));
        assertEquals("`{string}`'s layout must be text", GbTimeError.trap(() -> string(d, 42L)));
    }

    @Test
    void typeNames() {
        assertEquals("string", typeName("x"));
        assertEquals("boolean", typeName(true));
        assertEquals("number", typeName(1.5));
        assertEquals("number", typeName(GbNumber.integer(1)));
        assertEquals("array", typeName(List.of()));
        assertEquals("record", typeName(Map.of()));
        assertEquals("duration", typeName(GbDurations.literal("1 hour")));
        assertEquals("money", typeName(Money.of("USD", "1.00")));
        assertEquals("nothing", typeName(null));
        assertEquals("nothing", typeName(Missing.NOTHING));
        assertEquals("unknown", typeName(Missing.UNKNOWN));
        assertEquals("Object", typeName(new Object()));
    }
}
