package org.gbasic.migration.examples.datetime_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Dates;

import static org.gbasic.migration.runtime.GbCalendar.parseDate;

/** examples/datetime_cookbook/05_business_calendar.bas */
public final class Example05BusinessCalendar {
    private Example05BusinessCalendar() {}

    public static void main(String[] args) {
        var cal = Dates.calendar(Map.of());
        var mon = parseDate("2026-08-17");
        var sat = parseDate("2026-08-15");
        GbPrint.print("Monday works : " + GbPrint.format(Dates.isBusinessDay(mon, cal)));
        GbPrint.print("Saturday not : " + GbPrint.format(Dates.isBusinessDay(sat, cal)));

        var xmasStamp = parseDate("2026-12-25 09:30:00");
        var hcal = Dates.calendar(Map.of("holidays", List.of(xmasStamp)));
        var eve = parseDate("2026-12-24");
        GbPrint.print("after Dec 24 : " + GbPrint.format(Dates.nextBusinessDay(eve, hcal)));

        GbPrint.print("5 bdays on   : " + GbPrint.format(Dates.addBusinessDays(mon, 5, hcal)));
        GbPrint.print("1 bday back  : " + GbPrint.format(Dates.addBusinessDays(mon, -1, hcal)));

        var fri = parseDate("2026-08-21");
        GbPrint.print("Mon..Fri     : " + GbPrint.format(Dates.businessDaysBetween(mon, fri, cal)) + " working days");

        var july4 = parseDate("2026-07-04");
        var us = Dates.calendar(Map.of("holidays", List.of(july4), "observe", "nearest"));
        var fri3 = parseDate("2026-07-03");
        var thu2 = parseDate("2026-07-02");
        GbPrint.print("Jul 3 off    : " + GbPrint.format(!Dates.isBusinessDay(fri3, us)));
        GbPrint.print("after Jul 2  : " + GbPrint.format(Dates.nextBusinessDay(thu2, us)));
    }
}
