package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDateTime.Precision;

import static org.gbasic.migration.runtime.GbDateTime.Precision.*;
import static org.gbasic.migration.runtime.GbDateTimeText.Kind.DATE;
import static org.gbasic.migration.runtime.GbDateTimeText.read;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class DatetimeLensOperatorTest {
    private DatetimeLensOperatorTest() {}

    public static void main(String[] args) {
        GbDateTime base = read(DATE, "2026-05-15 14:30:20");
        GbDateTime sameDayLater = read(DATE, "2026-05-15 23:59:59");
        GbDateTime nextDay = read(DATE, "2026-05-16 00:00:00");
        report(base, DAY, "=", sameDayLater, "day equals");
        report(base, DAY, "<", nextDay, "day less");
        report(base, DAY, "<=", sameDayLater, "day less or equal");
        report(base, DAY, ">", read(DATE, "2026-05-14 23:59:59"), "day greater");
        report(base, DAY, ">=", sameDayLater, "day greater or equal");
        report(base, DAY, "!=", nextDay, "day not equal");
        report(base, DAY, "!<", sameDayLater, "day not less");
        report(base, DAY, "!>", sameDayLater, "day not greater");

        report(base, MONTH, "=", read(DATE, "2026-05-31 23:59:59"), "month equals");
        report(base, MONTH, "<", read(DATE, "2026-06-01 00:00:00"), "month less");
        report(base, YEAR, "=", read(DATE, "2026-12-31 23:59:59"), "year equals");
        report(base, YEAR, "<", read(DATE, "2027-01-01 00:00:00"), "year less");
        report(base, HOUR, "=", read(DATE, "2026-05-15 14:59:59"), "hour equals");
        report(base, HOUR, "<", read(DATE, "2026-05-15 15:00:00"), "hour less");
        report(base, MINUTE, "=", read(DATE, "2026-05-15 14:30:59"), "minute equals");
        report(base, MINUTE, "<", read(DATE, "2026-05-15 14:31:00"), "minute less");
        report(base, SECOND, "=", read(DATE, "2026-05-15 14:30:20"), "second equals");
        report(base, SECOND, "<", read(DATE, "2026-05-15 14:30:21"), "second less");
        report(base, null, "!=", sameDayLater, "bare exact unchanged");
        report(base, DAY, "=", sameDayLater, "old day lens still works");
    }

    private static void report(GbDateTime left, Precision lens, String op, GbDateTime right, String text) {
        if (left.compare(op, right, lens)) {
            print(text);
        }
    }
}
