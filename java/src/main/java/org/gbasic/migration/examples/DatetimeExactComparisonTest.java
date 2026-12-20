package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDateTime.Precision;
import org.gbasic.migration.runtime.GbPrint;

import java.util.ArrayList;
import java.util.List;

import static org.gbasic.migration.runtime.GbCalendar.compare;
import static org.gbasic.migration.runtime.GbCalendar.equalThrough;
import static org.gbasic.migration.runtime.GbCalendar.parseDate;

/** examples/datetime_exact_comparison_test.bas: exact datetime equality, lenses, ordering. */
public final class DatetimeExactComparisonTest {
    private DatetimeExactComparisonTest() {}

    private static boolean eq(GbDateTime left, GbDateTime right) {
        return compare(left, right) == 0;
    }

    /** unique(): first occurrence of each exactly-equal value, in order. */
    static List<GbDateTime> unique(List<GbDateTime> values) {
        List<GbDateTime> kept = new ArrayList<>();
        for (GbDateTime value : values) {
            if (kept.stream().noneMatch(k -> eq(k, value))) {
                kept.add(value);
            }
        }
        return kept;
    }

    public static void main(String[] args) {
        GbDateTime sameA = parseDate("2026-05-15");
        GbDateTime sameB = parseDate("2026-05-15");
        GbDateTime sameC = parseDate("2026-05-15");
        if (eq(sameA, sameB) && eq(sameB, sameC) && eq(sameA, sameC)) {
            GbPrint.print("transitive equality");
        }

        GbDateTime dayValue = parseDate("2026-05-15");
        GbDateTime timestampValue = parseDate("2026-05-15 12:05:03");
        GbDateTime monthValue = parseDate("2026-05");
        GbDateTime yearValue = parseDate("2026");
        GbDateTime juneValue = parseDate("2026-06-20");

        if (!eq(dayValue, timestampValue)) {
            GbPrint.print("same day different precision not equal");
        }
        if (!eq(yearValue, dayValue)) {
            GbPrint.print("same year different precision not equal");
        }
        if (!eq(yearValue, juneValue) && !eq(dayValue, juneValue)) {
            GbPrint.print("old non-transitive chain removed");
        }
        if (equalThrough(dayValue, timestampValue, Precision.DAY)) {
            GbPrint.print("brace day lens");
        }
        if (equalThrough(dayValue, timestampValue, Precision.DAY)) {
            GbPrint.print("old day lens");
        }
        if (equalThrough(monthValue, dayValue, Precision.MONTH)) {
            GbPrint.print("brace month lens");
        }
        if (equalThrough(monthValue, dayValue, Precision.MONTH)) {
            GbPrint.print("old month lens");
        }
        if (compare(dayValue, timestampValue) < 0) {
            GbPrint.print("instant ordering");
        }

        GbDateTime y = parseDate("2026");
        GbDateTime m = parseDate("2026-01");
        GbDateTime d = parseDate("2026-01-01");
        GbDateTime s = parseDate("2026-01-01 00:00:00");
        List<GbDateTime> sorted = new ArrayList<>(List.of(s, d, y, m));
        sorted.sort(org.gbasic.migration.runtime.GbCalendar::compare);
        GbPrint.print(sorted.get(0));
        GbPrint.print(sorted.get(1));
        GbPrint.print(sorted.get(2));
        GbPrint.print(sorted.get(3));

        GbDateTime d1 = parseDate("2026-05-15");
        GbDateTime d2 = parseDate("2026-05-15 00:00:00");
        GbDateTime d3 = parseDate("2026-05-15");
        List<GbDateTime> uniqueValues = unique(List.of(d1, d2, d3));
        GbPrint.print((long) uniqueValues.size());
        GbPrint.print(uniqueValues.get(0));
        GbPrint.print(uniqueValues.get(1));
    }
}
