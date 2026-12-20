package org.gbasic.migration.examples.chart_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Chart;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Example06Histogram {
    private Example06Histogram() {}

    public static void main(String[] args) {
        var returns = observations();
        String svg = auto(returns);
        GbPrint.print("auto bins: " + svg.codePointCount(0, svg.length()) + " chars");

        String fixed = fixed(returns);
        GbPrint.print("fixed bins: " + fixed.codePointCount(0, fixed.length()) + " chars");
    }

    static List<?> observations() {
        return List.of(new BigDecimal("0.1"), new BigDecimal("0.3"), new BigDecimal("0.2"),
                new BigDecimal("0.25"), new BigDecimal("-0.1"), new BigDecimal("0.15"),
                new BigDecimal("0.4"), new BigDecimal("0.18"), new BigDecimal("0.22"), UNKNOWN);
    }

    static String auto(List<?> returns) {
        return Chart.histogramXy(returns);
    }

    static String fixed(List<?> returns) {
        var spec = Chart.spec("histogram", Map.of("r", returns));
        spec = Chart.x(spec, "r");
        spec = Chart.options(spec, Map.of("bins", 4));
        return Chart.render(spec);
    }
}
