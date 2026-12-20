package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbPrint;

import java.util.List;

import static org.gbasic.migration.runtime.GbCalendar.between;
import static org.gbasic.migration.runtime.GbCalendar.minus;
import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbCalendar.plus;
import static org.gbasic.migration.runtime.GbDurations.add;
import static org.gbasic.migration.runtime.GbDurations.compare;
import static org.gbasic.migration.runtime.GbDurations.divide;
import static org.gbasic.migration.runtime.GbDurations.equal;
import static org.gbasic.migration.runtime.GbDurations.literal;
import static org.gbasic.migration.runtime.GbDurations.multiply;
import static org.gbasic.migration.runtime.GbDurations.subtract;

/** examples/datetime_arithmetic_test.bas: the month rule, datetime subtraction, duration algebra. */
public final class DatetimeArithmeticTest {
    private DatetimeArithmeticTest() {}

    static long check(String label, Object got, Object want) {
        String gotText = GbPrint.format(got);
        String wantText = GbPrint.format(want);
        if (gotText.equals(wantText)) {
            GbPrint.print("ok " + label);
        } else {
            GbPrint.print("MISMATCH " + label + ": got " + gotText + " want " + wantText);
        }
        return 0;
    }

    private static boolean contains(List<GbDuration> items, GbDuration wanted) {
        return items.stream().anyMatch(item -> equal(item, wanted));
    }

    public static void main(String[] args) {
        GbDateTime jan31 = parseDate("2026-01-31");
        GbDateTime feb29 = parseDate("2024-02-29");
        GbDateTime mar31 = parseDate("2026-03-31");
        GbDateTime feb01 = parseDate("2026-02-01");
        GbDuration oneMonth = literal("1 month");

        check("Jan31 + 1 month        ", plus(jan31, oneMonth), "2026-02-28");
        check("Jan31 + 1 month + 1 day", plus(plus(jan31, oneMonth), literal("1 day")), "2026-03-01");
        check("Feb29 + 1 year         ", plus(feb29, literal("1 year")), "2025-02-28");
        check("Mar31 + 1 month        ", plus(mar31, oneMonth), "2026-04-30");
        check("Feb01 + 1 month        ", plus(feb01, oneMonth), "2026-03-01");
        check("Mar31 - 1 month        ", minus(mar31, oneMonth), "2026-02-28");
        check("Jan31 + 13 months      ", plus(jan31, literal("1 year 1 month")), "2027-02-28");
        check("(Jan31+1mo)-1mo != Jan31", minus(plus(jan31, oneMonth), oneMonth), "2026-01-28");

        GbDateTime a = parseDate("2026-03-15 10:00:00");
        GbDateTime b = parseDate("2026-03-14 08:30:00");
        check("dt - dt                ", between(a, b), "1 day 1 hour 30 minutes");
        check("dt - dt (negative)     ", between(b, a), "-1 day -1 hour -30 minutes");
        check("dt - itself            ", between(a, a), "0 seconds");

        check("1h + 30m               ", add(literal("1 hour"), literal("30 minutes")), "1 hour 30 minutes");
        check("2h - 30m               ", subtract(literal("2 hours"), literal("30 minutes")), "1 hour 30 minutes");
        check("45m * 4                ", multiply(literal("45 minutes"), 4), "3 hours");
        check("4 * 45m                ", multiply(literal("45 minutes"), 4), "3 hours");
        check("1 day / 2              ", divide(literal("1 day"), 2), "12 hours");
        check("30m - 2h (signed)      ", subtract(literal("30 minutes"), literal("2 hours")), "-1 hour -30 minutes");
        check("1mo + 1mo              ", add(oneMonth, oneMonth), "2 months");
        check("14mo canonical         ", add(literal("7 months"), literal("7 months")), "1 year 2 months");
        check("months scale integer   ", multiply(oneMonth, 3), "3 months");
        check("mixed calendar+exact   ", add(oneMonth, literal("2 days")), "1 month 2 days");

        check("90m > 1h               ", compare(literal("90 minutes"), literal("1 hour")) > 0, true);
        check("1h < 90m               ", compare(literal("1 hour"), literal("90 minutes")) < 0, true);
        check("2h > 90m               ", compare(literal("2 hours"), literal("90 minutes")) > 0, true);
        check("25h > 1 day            ", compare(literal("25 hours"), literal("1 day")) > 0, true);
        check("1 week >= 7 days       ", compare(literal("1 week"), literal("7 days")) >= 0, true);
        check("59m <= 1h              ", compare(literal("59 minutes"), literal("1 hour")) <= 0, true);

        check("90m = 1h30m            ", equal(literal("90 minutes"), literal("1 hour 30 minutes")), true);
        check("1yr = 12mo             ", equal(literal("1 year"), literal("12 months")), true);
        check("1wk = 7d               ", equal(literal("1 week"), literal("7 days")), true);
        check("3wk = 21d              ", equal(literal("3 weeks"), literal("21 days")), true);
        check("1mo = 30d is FALSE     ", equal(oneMonth, literal("30 days")), false);
        check("1mo = 31d is FALSE     ", equal(oneMonth, literal("31 days")), false);
        check("1mo != 30d             ", !equal(oneMonth, literal("30 days")), true);

        List<GbDuration> slots = List.of(literal("30 minutes"), literal("1 hour"), literal("90 minutes"));
        check("contains 60m           ", contains(slots, literal("60 minutes")), true);
        check("contains 2h            ", contains(slots, literal("2 hours")), false);
    }
}
