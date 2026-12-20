package org.gbasic.migration.examples.chart_cookbook;

import java.util.List;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Chart;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

/** examples/chart_cookbook/09_sparklines.bas */
public final class Example09Sparklines {
    private Example09Sparklines() {}

    public static void main(String[] args) {
        var week = List.of(3, 1, 4, UNKNOWN, 5, 9, 2);
        GbPrint.print(Chart.sparkline(week));
    }
}
