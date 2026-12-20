package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbCalendar;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Dates;

/** examples/dates_lib_test.bas */
public final class DatesLibTest {
    private DatesLibTest() {}

    public static void main(String[] args) {
        var today = GbCalendar.parseDate("2026-05-15");
        GbPrint.print(Dates.endOfMonth(today));
        GbPrint.print(Dates.nextMonday(today));
        GbPrint.print(Dates.dayname(today));
    }
}
