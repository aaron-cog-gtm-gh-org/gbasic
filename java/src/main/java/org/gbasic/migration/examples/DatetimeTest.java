package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDateTime;

import static org.gbasic.migration.runtime.GbDateTime.Precision.DAY;
import static org.gbasic.migration.runtime.GbDateTime.Precision.MONTH;
import static org.gbasic.migration.runtime.GbDateTimeText.Kind.DATE;
import static org.gbasic.migration.runtime.GbDateTimeText.read;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class DatetimeTest {
    private DatetimeTest() {}

    public static void main(String[] args) {
        GbDateTime d = read(DATE, "2026-05-15");
        GbDateTime m = read(DATE, "2026-05-15 12:05:03");
        GbDateTime month = read(DATE, "2026-05");

        if (d.compare("!=", m, null)) {
            print("different precision");
        }
        if (d.compare("=", m, DAY)) {
            print("same day");
        }
        if (month.compare("!=", d, null)) {
            print("different month precision");
        }
        if (month.compare("=", d, MONTH)) {
            print("same month");
        }
        GbDateTime later = read(DATE, "2026-05-16");
        if (later.compare(">", d, null)) {
            print("later");
        }
    }
}
