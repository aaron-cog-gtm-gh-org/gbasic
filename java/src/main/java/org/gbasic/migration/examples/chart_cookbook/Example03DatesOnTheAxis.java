package org.gbasic.migration.examples.chart_cookbook;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Chart;

import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbCalendar.parseDate;
import static org.gbasic.migration.runtime.GbCalendar.plus;
import static org.gbasic.migration.runtime.GbDurations.literal;

public final class Example03DatesOnTheAxis {
    private Example03DatesOnTheAxis() {}

    public static void main(String[] args) {
        String svg = render();
        GbPrint.print("labels are dates: " + svg.contains(">2026-02-10</text>"));
        GbPrint.print(svg.codePointCount(0, svg.length()) + " chars");
    }

    static String render() {
        GbDateTime d1 = parseDate("2026-01-31");
        var trend = Map.of(
                "day", List.of(d1, plus(d1, literal("14 days")), plus(d1, literal("28 days")), plus(d1, literal("42 days"))),
                "users", List.of(120, 180, 260, 410));
        return Chart.line(trend, "day", "users");
    }
}
