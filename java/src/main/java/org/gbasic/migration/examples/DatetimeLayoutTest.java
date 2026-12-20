package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbTimeError;

import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbCalendar.parseDateTime;
import static org.gbasic.migration.runtime.GbCalendar.parseTime;
import static org.gbasic.migration.runtime.GbDateLayout.string;

/** examples/datetime_layout_test.bas: {string "LAYOUT"} rendering, its tokens and its refusals. */
public final class DatetimeLayoutTest {
    private DatetimeLayoutTest() {}

    static void check(String label, Object got, Object want) {
        String gotText = GbPrint.format(got);
        String wantText = GbPrint.format(want);
        if (gotText.equals(wantText)) {
            GbPrint.print("ok   " + label);
        } else {
            GbPrint.print("MISMATCH " + label + ": got " + gotText + ", want " + wantText);
        }
    }

    /** {trimmed}: ASCII whitespace (C isspace) off both ends. */
    static String trimmed(String text) {
        int start = 0;
        int end = text.length();
        while (start < end && isSpace(text.charAt(start))) {
            start++;
        }
        while (end > start && isSpace(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(start, end);
    }

    private static boolean isSpace(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == 0x0B || c == '\f' || c == '\r';
    }

    private static String refusal(Object value, Object... layouts) {
        return GbTimeError.trap(() -> string(value, layouts));
    }

    public static void main(String[] args) {
        GbDateTime d = parseDateTime("2026-03-07 14:05:09");

        GbPrint.print("-- the common layouts");
        check("ISO date             ", string(d, "YYYY-MM-DD"), "2026-03-07");
        check("ISO date and time    ", string(d, "YYYY-MM-DD hh:mm:ss"), "2026-03-07 14:05:09");
        check("and it equals {string}", string(d, "YYYY-MM-DD hh:mm:ss"), GbPrint.format(d));
        check("day first            ", string(d, "DD/MM/YYYY"), "07/03/2026");
        check("month first          ", string(d, "M/D/YY"), "3/7/26");
        check("no separators at all ", string(d, "YYYYMMDD"), "20260307");

        GbPrint.print("");
        GbPrint.print("-- 1 or 2 letters a NUMBER, 3 a SHORT name, 4 a LONG name");
        check("M  the month number  ", string(d, "M"), "3");
        check("MM zero-padded       ", string(d, "MM"), "03");
        check("MMM  short           ", string(d, "MMM"), "Mar");
        check("MMMM long            ", string(d, "MMMM"), "March");
        check("D  the day number    ", string(d, "D"), "7");
        check("DD zero-padded       ", string(d, "DD"), "07");
        check("DDD  short day name  ", string(d, "DDD"), "Sat");
        check("DDDD long day name   ", string(d, "DDDD"), "Saturday");
        check("YY two digits        ", string(d, "YY"), "26");
        check("a sentence of them   ", string(d, "DDDD, D MMMM YYYY"), "Saturday, 7 March 2026");

        GbPrint.print("");
        GbPrint.print("-- weekdays against an OUTSIDE ORACLE");
        check("2026-01-01 (branch)  ", string(parseDate("2026-01-01"), "DDDD"), "Thursday");
        check("2026-02-01 (branch)  ", string(parseDate("2026-02-01"), "DDDD"), "Sunday");
        check("2024-02-29 leap      ", string(parseDate("2024-02-29"), "DDDD"), "Thursday");
        check("2000-02-29 century   ", string(parseDate("2000-02-29"), "DDDD"), "Tuesday");
        check("1900-03-01 non-leap  ", string(parseDate("1900-03-01"), "DDDD"), "Thursday");
        check("1970-01-01 epoch     ", string(parseDate("1970-01-01"), "DDDD"), "Thursday");
        check("2026-12-31           ", string(parseDate("2026-12-31"), "DDDD"), "Thursday");

        GbPrint.print("");
        GbPrint.print("-- THE 12-HOUR CLOCK IS IMPLICIT: am/pm in the layout switches it");
        check("24-hour by default   ", string(d, "hh:mm"), "14:05");
        check("12-hour with pm      ", string(d, "h:mm pm"), "2:05 pm");
        check("the CASE you wrote   ", string(d, "h:mm PM"), "2:05 PM");
        check("midnight is 12 am    ", string(parseDateTime("2026-03-07 00:00:00"), "h:mm pm"), "12:00 am");
        check("noon is 12 pm        ", string(parseDateTime("2026-03-07 12:00:00"), "h:mm pm"), "12:00 pm");
        check("11:59 is am          ", string(parseDateTime("2026-03-07 11:59:00"), "h:mm pm"), "11:59 am");
        check("23:59 is 11:59 pm    ", string(parseDateTime("2026-03-07 23:59:00"), "h:mm pm"), "11:59 pm");

        GbPrint.print("");
        GbPrint.print("-- what the value does NOT carry");
        GbDateTime dateonly = parseDate("2026-03-07");
        check("a date has midnight  ", string(dateonly, "YYYY-MM-DD hh:mm:ss"), "2026-03-07 00:00:00");
        GbDateTime t = parseTime("14:05:09");
        check("a time renders a time", string(t, "hh:mm:ss"), "14:05:09");
        check("but not a date token ", refusal(t, "YYYY").contains("needs a date"), true);

        GbPrint.print("");
        GbPrint.print("-- refusals, each beside a legal neighbour");
        String message = refusal(d, "ZZZ");
        check("an unknown token     ", message.contains("not a date layout token"), true);
        check("and it NAMES the run ", message.contains("ZZZ"), true);
        check("prose is refused     ", refusal(d, "Business hh:mm").contains("Business"), true);
        check("YYY means nothing    ", refusal(d, "YYY").contains("YYY"), true);
        check("a non-date subject   ", refusal(42L, "YYYY").contains("applies to a date"), true);
        check("two layouts          ", refusal(d, "YYYY", "MM").contains("takes ONE layout"), true);
        String plain = GbPrint.format(d);
        check("CONTROL {string}d    ", plain, "2026-03-07 14:05:09");
        check("CONTROL on a number  ", GbPrint.format(42L), "42");
        check("CONTROL prose outside", "Posted " + string(d, "D MMM YYYY"), "Posted 7 Mar 2026");
        String raw = "  2026-03-07 14:05:09  ";
        check("CONTROL in a chain   ", string(parseDateTime(trimmed(raw)), "D MMM YYYY"), "7 Mar 2026");
    }
}
