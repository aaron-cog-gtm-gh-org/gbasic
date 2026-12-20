package org.gbasic.migration.examples.chart_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Chart;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

/** examples/chart_cookbook/08_heatmap.bas */
public final class Example08Heatmap {
    private Example08Heatmap() {}

    static String render() {
        var names = List.of("price", "volume", "spread");
        var positive = GbNumber.parse("0.62");
        var negative = GbNumber.parse("-0.18");
        var matrix = List.of(List.of(1, positive, negative), List.of(positive, 1, UNKNOWN),
                List.of(negative, UNKNOWN, 1));
        Chart.Spec spec = Chart.spec("heatmap", Map.of("rows", names, "cols", names, "matrix", matrix));
        return Chart.render(Chart.options(spec, Map.of("heat_min", -1, "heat_max", 1)));
    }

    public static void main(String[] args) {
        String svg = render();
        GbPrint.print("diagonal is the hot stop: " + GbPrint.format(svg.contains("#b2182b")));
        GbPrint.print("missing cells are gray:   " + GbPrint.format(svg.contains("#eeeeee")));
        GbPrint.print(svg.codePointCount(0, svg.length()) + " chars");
    }
}
