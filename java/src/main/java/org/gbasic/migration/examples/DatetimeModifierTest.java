package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;

import static org.gbasic.migration.runtime.GbDateTime.Precision.DAY;
import static org.gbasic.migration.runtime.GbDateTimeText.Kind.DATE;
import static org.gbasic.migration.runtime.GbDateTimeText.Kind.DATETIME;
import static org.gbasic.migration.runtime.GbDateTimeText.read;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class DatetimeModifierTest {
    private DatetimeModifierTest() {}

    public static void main(String[] args) {
        GbDateTime a = read(DATETIME, "2026-05-15");
        GbDateTime b = read(DATETIME, "2026-05-15 12:05:03");

        print(a);
        print(b);
        print(a.timeOnly() ? "time" : "datetime");
        if (a.compare("=", b, DAY)) {
            print("same day via lens");
        }
        if (a.compare("!=", b, null)) {
            print("different instant");
        }
        GbDateTime c = read(DATE, "2026-05-15");
        if (a.compare("!=", c, null)) {
            print("datetime is second-precise, date-only is day-precise");
        }
        print(a.plus(GbDuration.fromTotals(0, 2 * 3600)));
    }
}
