package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbTimeError;

import static org.gbasic.migration.runtime.GbCalendar.parseDateTime;

/** examples/datetime_iso_test.bas: ISO 8601's T separator, Z, and offsets converted to UTC. */
public final class DatetimeIsoTest {
    private DatetimeIsoTest() {}

    static void check(String label, Object got, Object want) {
        String gotText = GbPrint.format(got);
        String wantText = GbPrint.format(want);
        if (gotText.equals(wantText)) {
            GbPrint.print("ok   " + label);
        } else {
            GbPrint.print("MISMATCH " + label + ": got " + gotText + ", want " + wantText);
        }
    }

    private static boolean refusedAsNotIsoLike(String text) {
        return GbTimeError.trap(() -> parseDateTime(text)).contains("ISO-like");
    }

    public static void main(String[] args) {
        GbPrint.print("-- the T separator is a separator and nothing more");
        Object a = parseDateTime("2026-03-07T14:05:09");
        check("T parses            ", a, "2026-03-07 14:05:09");
        Object b = parseDateTime("2026-03-07 14:05:09");
        check("and agrees with space", b, a);

        GbPrint.print("");
        GbPrint.print("-- Z is UTC, so the civil fields already ARE the answer");
        check("Z is a no-op        ", parseDateTime("2026-03-07T14:05:09Z"), "2026-03-07 14:05:09");
        check("with a space too    ", parseDateTime("2026-03-07 14:05:09Z"), "2026-03-07 14:05:09");
        check("+00:00 likewise     ", parseDateTime("2026-03-07T14:05:09+00:00"), "2026-03-07 14:05:09");

        GbPrint.print("");
        GbPrint.print("-- a non-zero offset converts to UTC, and the SIGN is the whole point");
        Object f = parseDateTime("2026-03-07T14:05:09+02:00");
        check("+02:00 goes BACK    ", f, "2026-03-07 12:05:09");
        check("-05:00 goes FORWARD ", parseDateTime("2026-03-07T14:05:09-05:00"), "2026-03-07 19:05:09");

        GbPrint.print("");
        GbPrint.print("-- the compact spellings of the same offset agree");
        check("+0200               ", parseDateTime("2026-03-07T14:05:09+0200"), f);
        check("+02                 ", parseDateTime("2026-03-07T14:05:09+02"), f);

        GbPrint.print("");
        GbPrint.print("-- IT IS DATE ARITHMETIC, NOT HOUR SUBTRACTION");
        check("crosses a year      ", parseDateTime("2026-01-01T00:30:00+02:00"), "2025-12-31 22:30:00");
        check("and a month         ", parseDateTime("2026-03-01T00:30:00+02:00"), "2026-02-28 22:30:00");

        GbPrint.print("");
        GbPrint.print("-- lower precisions keep theirs");
        check("minute precision    ", parseDateTime("2026-03-07T14:05Z"), "2026-03-07 14:05:00");
        check("hour precision      ", parseDateTime("2026-03-07T14Z"), "2026-03-07 14:00:00");

        GbPrint.print("");
        GbPrint.print("-- CONTROLS: a bare date ends in `-07` and is NOT an offset");
        check("a bare date         ", parseDateTime("2026-03-07"), "2026-03-07 00:00:00");
        check("month precision     ", parseDateTime("2026-03"), "2026-03-01 00:00:00");
        check("year precision      ", parseDateTime("2026"), "2026-01-01 00:00:00");

        GbPrint.print("");
        GbPrint.print("-- CONTROLS: and the refusals, so this is not `accept anything`");
        check("a zone with no time ", refusedAsNotIsoLike("2026-03-07Z"), true);
        check("an impossible offset", refusedAsNotIsoLike("2026-03-07T14:05:09+99:00"), true);
        check("a bare sign         ", refusedAsNotIsoLike("2026-03-07T14:05:09+"), true);
        check("trailing junk       ", refusedAsNotIsoLike("2026-03-07T14:05:09x"), true);
        check("some other letter   ", refusedAsNotIsoLike("2026-03-07X14:05:09"), true);
    }
}
