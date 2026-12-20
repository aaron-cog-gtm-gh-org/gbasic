package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.util.function.Supplier;

import org.gbasic.migration.runtime.GbDateTimeText.Kind;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbDateTimeText.Kind.DATE;
import static org.gbasic.migration.runtime.GbDateTimeText.Kind.DATETIME;
import static org.gbasic.migration.runtime.GbDateTimeText.Kind.TIME;
import static org.gbasic.migration.runtime.GbDateTimeText.read;
import static org.gbasic.migration.runtime.GbDateTimeText.render;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class DatetimeReadLayoutTest {
    private DatetimeReadLayoutTest() {}

    public static void main(String[] args) {
        print("-- one layout, each shape the notation can read");
        check("day first            ", read(DATE, "07/03/2026", "DD/MM/YYYY"), "2026-03-07");
        check("month first          ", read(DATE, "07/03/2026", "MM/DD/YYYY"), "2026-07-03");
        check("a short month name   ", read(DATE, "7 Mar 2026", "D MMM YYYY"), "2026-03-07");
        check("long names, and a day", read(DATE, "Saturday, 7 March 2026", "DDDD, D MMMM YYYY"), "2026-03-07");
        check("no separators        ", read(DATE, "20260307", "YYYYMMDD"), "2026-03-07");
        check("a full timestamp     ", read(DATETIME, "2026-03-07 14:05:09", "YYYY-MM-DD hh:mm:ss"), "2026-03-07 14:05:09");
        check("12-hour, pm          ", read(DATETIME, "7 Mar 2026 2:05 pm", "D MMM YYYY h:mm pm"), "2026-03-07 14:05:00");
        check("12-hour, midnight    ", read(DATETIME, "7 Mar 2026 12:30 am", "D MMM YYYY h:mm pm"), "2026-03-07 00:30:00");
        check("12-hour, noon        ", read(DATETIME, "7 Mar 2026 12:30 pm", "D MMM YYYY h:mm pm"), "2026-03-07 12:30:00");
        check("a time only          ", read(TIME, "14:05", "hh:mm"), "14:05");

        section("a two-digit year takes the POSIX pivot: 00-68 this century, 69-99 the last");
        check("26 is 2026           ", read(DATE, "26-03-07", "YY-MM-DD"), "2026-03-07");
        check("68 is 2068           ", read(DATE, "68-03-07", "YY-MM-DD"), "2068-03-07");
        check("69 is 1969           ", read(DATE, "69-03-07", "YY-MM-DD"), "1969-03-07");
        check("99 is 1999           ", read(DATE, "99-12-31", "YY-MM-DD"), "1999-12-31");

        section("A LIST, AND THE ORDER IS THE DECLARATION");
        var o = read(DATE, "07/03/2026", "DD/MM/YYYY", "MM/DD/YYYY");
        var p = read(DATE, "07/03/2026", "MM/DD/YYYY", "DD/MM/YYYY");
        check("dmy declared first   ", o, "2026-03-07");
        check("mdy declared first   ", p, "2026-07-03");
        check("and they DIFFER      ", o.compareExact(p) == 0, false);

        section("and the list disambiguates itself where the data allows");
        check("03/15 can only be mdy", read(DATE, "03/15/2026", "DD/MM/YYYY", "MM/DD/YYYY"), "2026-03-15");
        check("15/03 can only be dmy", read(DATE, "15/03/2026", "MM/DD/YYYY", "DD/MM/YYYY"), "2026-03-15");
        check("the third candidate  ", read(DATE, "7 Mar 2026", "YYYY-MM-DD", "DD/MM/YYYY", "D MMM YYYY"), "2026-03-07");

        section("refusals, each beside a legal neighbour");
        String bad = message(() -> read(DATE, "Sunday, 7 March 2026", "DDDD, D MMMM YYYY"));
        check("a contradictory day  ", bad.contains("was a Saturday, not a Sunday"), true);
        String none = message(() -> read(DATE, "7 Mar 2026", "YYYY-MM-DD", "DD/MM/YYYY"));
        check("names the text       ", none.contains("7 Mar 2026"), true);
        check("and both layouts     ", none.contains("DD/MM/YYYY"), true);
        check("day 32               ", message(() -> read(DATE, "32/01/2026", "DD/MM/YYYY"))
                .contains("January 2026 has 31 days"), true);
        check("trailing text        ", message(() -> read(DATE, "07/03/2026 extra", "DD/MM/YYYY"))
                .contains("does not fit"), true);
        check("text too short       ", message(() -> read(DATE, "07/03", "DD/MM/YYYY"))
                .contains("does not fit"), true);
        check("hour 13 with pm      ", message(() -> read(DATETIME, "2026-03-07 13:05 pm", "YYYY-MM-DD hh:mm pm"))
                .contains("does not fit"), true);
        check("a non-text subject   ", message(() -> read(DATE, 42, "YYYY")).contains("reads TEXT"), true);

        section("A DAY THAT DOES NOT EXIST IN THAT MONTH");
        fault("29 Feb in a non-leap ", DATE, "2026-02-29", "date",
                "2026 was not a leap year, so February 2026 has 28 days");
        fault("30 Feb ever          ", DATE, "2026-02-30", "date", "February 2026 has 28 days");
        fault("31 April             ", DATE, "2026-04-31", "date", "April 2026 has 30 days");
        fault("31 June via a layout ", DATE, "2026-06-31", "date", "June 2026 has 30 days", "YYYY-MM-DD");
        check("CONTROL 2024 leap    ", read(DATE, "2024-02-29"), "2024-02-29");
        check("CONTROL 2000 leap    ", read(DATE, "2000-02-29"), "2000-02-29");
        fault("1900 is NOT leap     ", DATE, "1900-02-29", "date",
                "1900 was not a leap year, so February 1900 has 28 days");
        check("CONTROL 28 Feb       ", read(DATE, "2026-02-28"), "2026-02-28");
        check("CONTROL 30 April     ", read(DATE, "2026-04-30"), "2026-04-30");
        check("CONTROL 31 December  ", read(DATE, "2026-12-31"), "2026-12-31");

        section("CONTROLS: the no-argument forms are untouched");
        check("{date} ISO           ", read(DATE, "2026-03-07"), "2026-03-07");
        check("{datetime} ISO and Z ", read(DATETIME, "2026-03-07T14:05:09Z"), "2026-03-07 14:05:09");
        check("{time} ISO           ", read(TIME, "14:05:09"), "14:05:09");
        String shortLayout = "D MMM YYYY";
        check("read then render     ", render(read(DATE, "7 Mar 2026", shortLayout), shortLayout), "7 Mar 2026");
        String longLayout = "DDDD, D MMMM YYYY h:mm pm";
        check("and the long way     ", render(read(DATETIME, "Saturday, 7 March 2026 2:05 pm", longLayout), longLayout),
                "Saturday, 7 March 2026 2:05 pm");

        section("THE REFUSAL NAMES THE CAUSE, AND ONLY WHEN THERE IS ONE TO NAME");
        check("CONTROL malformed    ", message(() -> read(DATE, "not a date")),
                "date modifier expects an ISO-like date string");
        check("CONTROL malformed time", message(() -> read(TIME, "half past four")),
                "time modifier expects an ISO-like time string");
        check("CONTROL layout no fit", message(() -> read(DATE, "not a date at all", "YYYY-MM-DD"))
                .contains("does not fit any of the layouts"), true);
        fault("month out of range   ", DATE, "2026-13-01", "date", "a month is 1 to 12, not 13");
        fault("hour out of range    ", TIME, "25:00:00", "time", "an hour is 0 to 23, not 25");
        fault("minute out of range  ", TIME, "10:60:00", "time", "a minute is 0 to 59, not 60");
        fault("second out of range  ", TIME, "10:00:61", "time", "a second is 0 to 59, not 61");
        fault("{datetime} says date-time", DATETIME, "2026-02-30 10:00:00", "date-time", "February 2026 has 28 days");
        fault("wrong day name       ", DATE, "Sunday, 7 March 2026", "date",
                "7 March 2026 was a Saturday, not a Sunday", "DDDD, D MMMM YYYY");
        check("list names the reading", message(() -> read(DATE, "02/30/2026", "DD/MM/YYYY", "MM/DD/YYYY")),
                "`02/30/2026` is not a real date under any of the 2 layouts given to `{date}` -- read as \"DD/MM/YYYY\", a month is 1 to 12, not 30");
        check("CONTROL list still works", read(DATE, "03/15/2026", "DD/MM/YYYY", "MM/DD/YYYY"), "2026-03-15");
        fault("one layout, no clause", DATE, "30/02/2026", "date", "February 2026 has 28 days", "DD/MM/YYYY");
    }

    private static void fault(String label, Kind kind, String text, String noun, String cause, String... layouts) {
        check(label, message(() -> read(kind, text, layouts)), "`" + text + "` is not a real " + noun + " -- " + cause);
    }

    private static String message(Supplier<?> expression) {
        try {
            expression.get();
            return "";
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    private static void section(String title) {
        print("");
        print("-- " + title);
    }

    private static void check(String label, Object got, Object want) {
        check(System.out, label, got, want);
    }

    static void check(PrintStream out, String label, Object got, Object want) {
        String actual = GbPrint.format(got);
        String expected = GbPrint.format(want);
        if (actual.equals(expected)) {
            print(out, "ok   " + label);
        } else {
            print(out, "MISMATCH " + label + ": got " + actual + ", want " + expected);
        }
    }
}
