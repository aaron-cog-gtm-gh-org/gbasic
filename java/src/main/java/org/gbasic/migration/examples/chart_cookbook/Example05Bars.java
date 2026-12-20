package org.gbasic.migration.examples.chart_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Chart;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class Example05Bars {
    private static final List<String> QUARTERS = List.of("Q1", "Q2", "Q3", "Q4");
    private static final List<String> SERIES = List.of("earned", "paid");

    private Example05Bars() {}

    public static void main(String[] args) {
        var eps = frame(QUARTERS, new BigDecimal("-0.4"));
        String grouped = grouped(eps);
        GbPrint.print("grouped: " + grouped.codePointCount(0, grouped.length()) + " chars");

        var up = frame(QUARTERS, new BigDecimal("0.4"));
        String stacked = stacked(up);
        GbPrint.print("stacked: " + stacked.codePointCount(0, stacked.length()) + " chars");
    }

    static Map<String, List<?>> frame(List<String> quarters, BigDecimal thirdEarned) {
        return Map.of("q", quarters,
                "earned", List.of(new BigDecimal("1.2"), new BigDecimal("1.5"), thirdEarned, new BigDecimal("1.75")),
                "paid", List.of(new BigDecimal("0.5"), new BigDecimal("0.5"), new BigDecimal("0.5"), new BigDecimal("0.6")));
    }

    static String grouped(Map<String, List<?>> frame) {
        return Chart.bar(frame, "q", SERIES);
    }

    static String stacked(Map<String, List<?>> frame) {
        var spec = Chart.spec("bar", frame);
        spec = Chart.x(spec, "q");
        spec = Chart.y(spec, SERIES);
        spec = Chart.options(spec, Map.of("stacked", true));
        return Chart.render(spec);
    }
}
