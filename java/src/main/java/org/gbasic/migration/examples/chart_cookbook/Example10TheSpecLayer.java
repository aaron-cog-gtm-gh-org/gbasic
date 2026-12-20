package org.gbasic.migration.examples.chart_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Chart;

/** examples/chart_cookbook/10_the_spec_layer.bas */
public final class Example10TheSpecLayer {
    private Example10TheSpecLayer() {}

    static Chart.Spec spec() {
        var frame = Map.of("m", List.of(1, 2, 3, 4), "actual", List.of(10, 14, 9, 16),
                "plan", List.of(12, 12, 12, 12));
        Chart.Spec spec = Chart.spec("line", frame);
        spec = Chart.x(spec, "m");
        spec = Chart.y(spec, List.of("actual", "plan"));
        spec = Chart.title(spec, "Actual vs plan");
        spec = Chart.size(spec, 480, 240);
        return Chart.options(spec, Map.of("y_min", 0, "y_max", 20, "markers", true));
    }

    public static void main(String[] args) {
        Chart.Spec spec = spec();
        GbPrint.print("spec is data: kind=" + spec.kind() + " x=" + spec.x() + " series=" + spec.y().size());

        String svg = Chart.render(spec);
        GbPrint.print("title present: " + GbPrint.format(svg.contains(">Actual vs plan</text>")));

        String html = Chart.page(spec);
        GbPrint.print(html.substring(0, 15) + " ... " + html.codePointCount(0, html.length())
                + " chars of standalone page");
    }
}
