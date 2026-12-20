package org.gbasic.migration.examples.chart_cookbook;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Chart;

/** examples/chart_cookbook/11_dashboard_axes.bas */
public final class Example11DashboardAxes {
    private static final Pattern LINE_SEGMENT = Pattern.compile("L[0-9]");
    private static final Pattern RECTANGLE = Pattern.compile("<rect");
    private static final Pattern MONTH_LABEL = Pattern.compile(">2026-0");
    private static final Pattern KEY_ATTRIBUTE = Pattern.compile("data-key=");
    private static final Pattern BAR_ATTRIBUTES = Pattern.compile("data-series=\"[a-z]+\" data-key=\"[0-9-]+\"");

    private Example11DashboardAxes() {}

    static Map<String, List<?>> revenue() {
        return Map.of("month", List.of("2026-01", "2026-02", "2026-03", "2026-04"),
                "revenue", List.of(GbNumber.parse("4200.0"), GbNumber.parse("8100.0"), GbNumber.parse("6400.0"),
                        GbNumber.parse("9300.0")));
    }

    static Chart.Spec margin() {
        var frame = Map.of("month", List.of("2026-01", "2026-02"),
                "margin", List.of(GbNumber.parse("0.42"), GbNumber.parse("0.58")));
        return Chart.y(Chart.x(Chart.spec("line", frame), "month"), "margin");
    }

    private static long count(Pattern pattern, String svg) {
        return pattern.matcher(svg).results().count();
    }

    public static void main(String[] args) {
        var frame = revenue();
        var series = List.of("revenue");
        String line = Chart.line(frame, "month", series);
        String bars = Chart.bar(frame, "month", series);
        GbPrint.print("line points: " + (count(LINE_SEGMENT, line) + 1));
        GbPrint.print("bar rects:   " + count(RECTANGLE, bars));
        GbPrint.print("month labels on the line: " + count(MONTH_LABEL, line));

        Chart.Spec revenueLine = Chart.y(Chart.x(Chart.spec("line", frame), "month"), series);
        String money = Chart.render(Chart.options(revenueLine,
                Map.of("y_prefix", "$", "y_decimals", 2, "title", "Revenue")));
        GbPrint.print("money axis: " + GbPrint.format(money.contains(">$4,000.00<")));

        String percent = Chart.render(Chart.options(margin(), Map.of("y_scale", 100, "y_suffix", "%", "y_decimals", 0)));
        GbPrint.print("percent axis: " + GbPrint.format(percent.contains(">50%<")));

        Chart.Spec revenueBars = Chart.y(Chart.x(Chart.spec("bar", frame), "month"), series);
        String keyed = Chart.render(Chart.options(revenueBars, Map.of("mark_keys", true)));
        GbPrint.print("keyed marks: " + count(KEY_ATTRIBUTE, keyed));
        String firstBar = BAR_ATTRIBUTES.matcher(keyed).results().findFirst().orElseThrow().group();
        GbPrint.print("first bar:   " + firstBar);
    }
}
