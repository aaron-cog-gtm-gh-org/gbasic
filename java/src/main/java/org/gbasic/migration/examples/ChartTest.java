package org.gbasic.migration.examples;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Chart;

import static org.gbasic.migration.runtime.GbDateTime.Precision.DAY;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class ChartTest {
    private ChartTest() {}

    public static void main(String[] args) {
        var revenue = Map.of("m", List.of(1, 2, 3, 4, 5, 6),
                "revenue", List.of(1200, 1500, UNKNOWN, 2100, 2400, 2650),
                "cost", List.of(900, 950, 1000, 1100, GbNumber.inexact(Double.NaN), 1300));
        var line = Chart.y(Chart.x(Chart.spec("line", revenue), "m"), List.of("revenue", "cost"));
        line = Chart.title(line, "R&D <units> \"q\"");
        GbPrint.print(Chart.render(Chart.size(line, 480, 280)));

        LocalDate start = LocalDate.parse("2026-01-31");
        var balances = Map.of("day", List.of(GbDateTime.date(start, DAY),
                        GbDateTime.date(start.plusDays(14), DAY), GbDateTime.date(start.plusDays(28), DAY)),
                "balance", List.of(Money.of("USD", "1200.50"), Money.of("USD", "1350.25"), Money.of("USD", "1180.75")));
        GbPrint.print(Chart.line(balances, "day", "balance"));
        GbPrint.print(Chart.scatterXy(List.of(1, 2, 3, 4), List.of(4, 3, 5, 1)));
        GbPrint.print(Chart.lineXy(List.of(), List.of()));
    }
}
