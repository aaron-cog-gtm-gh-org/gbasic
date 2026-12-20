package org.gbasic.migration.examples.datetime_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Dates;

import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbText.concat;

/** examples/datetime_cookbook/06_date_expressions.bas: select and match civil dates. */
public final class Example06DateExpressions {
    private Example06DateExpressions() {}

    public static void main(String[] args) {
        var cal = Dates.calendar(Map.of());
        var d = parseDate("2026-08-17");

        GbPrint.print(concat("3rd Thursday      : ",
                Dates.select(Map.of("nth", 3, "weekday", "thursday", "within", "month"), d, cal)));
        GbPrint.print(concat("last Wednesday    : ",
                Dates.select(Map.of("nth", "last", "weekday", "wednesday", "within", "month"), d, cal)));
        GbPrint.print(concat("1st Tue after 15th: ",
                Dates.select(Map.of("nth", 1, "weekday", "tuesday", "after", Map.of("day", 15)), d, cal)));
        GbPrint.print(concat("1st Mon of quarter: ",
                Dates.select(Map.of("nth", 1, "weekday", "monday", "within", "quarter"), d, cal)));

        GbPrint.print(concat("on_or_after Mon   : ",
                Dates.select(Map.of("nth", 1, "weekday", "monday", "on_or_after", d), d, cal)));
        GbPrint.print(concat("after Mon         : ",
                Dates.select(Map.of("nth", 1, "weekday", "monday", "after", d), d, cal)));

        var xmas = parseDate("2026-12-25");
        var hcal = Dates.calendar(Map.of("holidays", List.of(xmas)));
        var mon28 = parseDate("2026-12-28");
        GbPrint.print(concat("last bday before  : ",
                Dates.select(Map.of("nth", 1, "kind", "business", "before", mon28), mon28, hcal)));

        var fifth = Dates.select(Map.of("nth", 5, "weekday", "tuesday", "within", "month"), d, cal);
        GbPrint.print(concat("5th Tuesday       : missing = ", fifth == UNKNOWN));

        var thu = parseDate("2026-08-20");
        GbPrint.print(concat("is 3rd Thursday?  : ",
                Dates.matches(thu, Map.of("nth", 3, "weekday", "thursday", "within", "month"), cal)));
    }
}
