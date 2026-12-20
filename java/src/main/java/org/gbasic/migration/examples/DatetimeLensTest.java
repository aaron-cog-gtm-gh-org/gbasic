package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDateTime.Precision;

import static org.gbasic.migration.runtime.GbDateTime.Precision.*;
import static org.gbasic.migration.runtime.GbDateTimeText.Kind.DATE;
import static org.gbasic.migration.runtime.GbDateTimeText.read;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class DatetimeLensTest {
    private DatetimeLensTest() {}

    public static void main(String[] args) {
        GbDateTime d = read(DATE, "2026-05-15 14:30:20");
        print(d.lens(YEAR));

        showMatch(d, MONTH, "2026-05", "same month");
        showMatch(d, DAY, "2026-05-15", "same day");
        showMatch(d, HOUR, "2026-05-15 14", "same hour");
        showMatch(d, MINUTE, "2026-05-15 14:30", "same minute");
        showMatch(d, SECOND, "2026-05-15 14:30:20", "same second");
    }

    private static void showMatch(GbDateTime value, Precision lens, String text, String label) {
        if (value.compare("=", read(DATE, text), lens)) {
            print(label);
        }
    }
}
