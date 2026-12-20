package org.gbasic.migration.examples.chart_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Chart;

import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Example02FramesAndSeries {
    private Example02FramesAndSeries() {}

    public static void main(String[] args) {
        String svg = render();
        GbPrint.print("two series:  " + svg.contains(">cost</text>"));
        GbPrint.print("gap in path: " + svg.contains(" M"));
        GbPrint.print(svg.codePointCount(0, svg.length()) + " chars");
    }

    static String render() {
        var quarters = Map.of(
                "q", List.of(1, 2, 3, 4, 5, 6),
                "revenue", List.of(1200, 1500, UNKNOWN, 2100, 2400, 2650),
                "cost", List.of(900, 950, 1000, 1100, 1150, 1300));
        return Chart.line(quarters, "q", List.of("revenue", "cost"));
    }
}
