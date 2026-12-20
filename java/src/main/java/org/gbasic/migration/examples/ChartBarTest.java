package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Chart;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class ChartBarTest {
    private ChartBarTest() {}

    public static void main(String[] args) {
        var quarters = List.of("Q1", "Q2", "Q3", "Q4");
        var dividends = List.of(GbNumber.parse("0.5"), GbNumber.parse("0.5"),
                GbNumber.parse("0.5"), GbNumber.parse("0.6"));
        var grouped = Map.of("q", quarters, "eps", List.of(GbNumber.parse("1.2"),
                GbNumber.parse("1.5"), GbNumber.parse("-0.4"), Money.of("USD", "1.75")), "div", dividends);
        GbPrint.print(Chart.bar(grouped, "q", List.of("eps", "div")));

        // examples/chart_bar_test.bas:18–29 replaces the first stacked spec without rendering it.
        var positive = Map.of("q", quarters, "eps", List.of(GbNumber.parse("1.2"),
                GbNumber.parse("1.5"), GbNumber.parse("0.4"), GbNumber.parse("1.75")), "div", dividends);
        var stacked = Chart.y(Chart.x(Chart.spec("bar", positive), "q"), List.of("eps", "div"));
        GbPrint.print(Chart.render(Chart.options(stacked, Map.of("stacked", true))));

        GbPrint.print(Chart.histogramXy(List.of(1, 2, 2, 3, 3, 3, 4, 4, 5, 9)));
        var histogram = Chart.x(Chart.spec("histogram",
                Map.of("r", List.of(0, 1, 2, 3, UNKNOWN, GbNumber.inexact(Double.NaN)))), "r");
        GbPrint.print(Chart.render(Chart.options(histogram, Map.of("bins", 2))));
        GbPrint.print(Chart.barXy(List.of("a&b", "c"), List.of(3, 4)));
    }
}
