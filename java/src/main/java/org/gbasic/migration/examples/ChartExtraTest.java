package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Chart;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class ChartExtraTest {
    private ChartExtraTest() {}

    public static void main(String[] args) {
        var pie = Chart.spec("pie", Map.of("k", List.of("A&B", "c", "d", "e"), "v", List.of(1, 1, 1, 1)));
        GbPrint.print(Chart.render(Chart.title(Chart.y(Chart.x(pie, "k"), "v"), "shares")));
        GbPrint.print(Chart.heatmap(List.of("x", "y"), List.of(
                List.of(0, GbNumber.parse("0.5")), List.of(UNKNOWN, 1))));
        GbPrint.print(Chart.sparkline(List.of(3, 1, 4, UNKNOWN, 5, 9)));
        GbPrint.print(Chart.areaXy(List.of(1, 2, 3, 4, 5), List.of(2, 5, UNKNOWN, 3, 4)));
    }
}
