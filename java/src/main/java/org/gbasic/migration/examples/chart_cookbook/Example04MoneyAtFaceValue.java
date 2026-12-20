package org.gbasic.migration.examples.chart_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Chart;

import java.util.List;
import java.util.Map;

public final class Example04MoneyAtFaceValue {
    private Example04MoneyAtFaceValue() {}

    public static void main(String[] args) {
        Money a = Money.of("USD", "1200.50");
        Money b = Money.of("USD", "1350.25");
        Money c = Money.of("USD", "1180.75");
        String svg = render(List.of(a, b, c));
        GbPrint.print("separated axis label: " + svg.contains(">1,250</text>"));
        GbPrint.print(svg.codePointCount(0, svg.length()) + " chars");
    }

    static String render(List<?> balances) {
        return Chart.line(Map.of("month", List.of(1, 2, 3), "balance", balances), "month", "balance");
    }
}
