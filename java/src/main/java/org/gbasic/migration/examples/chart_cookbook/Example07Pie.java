package org.gbasic.migration.examples.chart_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Chart;

/** examples/chart_cookbook/07_pie.bas */
public final class Example07Pie {
    private Example07Pie() {}

    static String render(List<?> budgets) {
        return Chart.pie(Map.of("dept", List.of("Eng", "Sales", "Ops"), "budget", budgets), "dept", "budget");
    }

    static String legendSummary(String svg) {
        return "legend shares: " + GbPrint.format(svg.contains("Eng 60%"))
                + " " + GbPrint.format(svg.contains("Ops 10%"));
    }

    public static void main(String[] args) {
        String svg = render(List.of(6, 3, 1));
        GbPrint.print(legendSummary(svg));
        GbPrint.print(svg.codePointCount(0, svg.length()) + " chars");
    }
}
