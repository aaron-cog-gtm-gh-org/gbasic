package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDateTime.Precision;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.gbasic.migration.runtime.GbCalendar.field;
import static org.gbasic.migration.runtime.GbCalendar.lens;
import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbDurations.literal;

/** examples/datetime_fields_test.bas: dot fields on datetimes and durations, the precision rule. */
public final class DatetimeFieldsTest {
    private DatetimeFieldsTest() {}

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

    private static boolean isUnknown(Object value) {
        return value == Missing.UNKNOWN;
    }

    private static long durationField(GbDuration d, String name) {
        return org.gbasic.migration.runtime.GbDurations.field(d, name);
    }

    public static void main(String[] args) {
        GbDateTime d = parseDate("2026-03-15 09:30:45");

        check("year        ", field(d, "year"), 2026L);
        check("month       ", field(d, "month"), 3L);
        check("day         ", field(d, "day"), 15L);
        check("hour        ", field(d, "hour"), 9L);
        check("minute      ", field(d, "minute"), 30L);
        check("second      ", field(d, "second"), 45L);
        check("precision   ", field(d, "precision"), "second");

        check("weekday Sun ", field(d, "weekday"), 7L);
        check("dayname     ", field(d, "dayname"), "Sunday");
        GbDateTime mon = parseDate("2026-03-16");
        check("weekday Mon ", field(mon, "weekday"), 1L);
        check("workday test", (Long) field(mon, "weekday") <= 5, true);

        check("day_of_year ", field(d, "day_of_year"), 74L);
        GbDateTime leap = parseDate("2024-12-31");
        check("doy leap    ", field(leap, "day_of_year"), 366L);

        check("time        ", field(d, "time"), "9 hours 30 minutes 45 seconds");

        GbDateTime m = lens(d, Precision.MONTH);
        check("m.year      ", field(m, "year"), 2026L);
        check("m.month     ", field(m, "month"), 3L);
        check("m.day unk   ", isUnknown(field(m, "day")), true);
        check("m.precision ", field(m, "precision"), "month");

        GbDateTime dayOnly = lens(d, Precision.DAY);
        check("d.hour unk  ", isUnknown(field(dayOnly, "hour")), true);
        check("d.time unk  ", isUnknown(field(dayOnly, "time")), true);
        check("d.weekday ok", field(dayOnly, "weekday"), 7L);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("at", d);
        check("r.at.year   ", field((GbDateTime) r.get("at"), "year"), 2026L);

        GbDuration dur = literal("1 year 2 months 3 weeks 4 days 5 hours 6 minutes 7 seconds");
        check("dur.years   ", durationField(dur, "years"), 1L);
        check("dur.months  ", durationField(dur, "months"), 2L);
        check("dur.weeks   ", durationField(dur, "weeks"), 3L);
        check("dur.days    ", durationField(dur, "days"), 4L);
        check("dur.hours   ", durationField(dur, "hours"), 5L);
        check("dur.minutes ", durationField(dur, "minutes"), 6L);
        check("dur.seconds ", durationField(dur, "seconds"), 7L);

        GbDuration t = literal("1 hour 30 minutes");
        check("total_secs  ", durationField(t, "total_seconds"), 5400L);
        GbDuration span = literal("2 days");
        check("2d total    ", durationField(span, "total_seconds"), 172800L);
    }
}
