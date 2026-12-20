package org.gbasic.migration.examples.finance_cookbook;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

/** Converted from examples/finance_cookbook/07_day_counts.bas. */
public final class Example07DayCounts {
    private Example07DayCounts() {}

    public static void main(String[] args) {
        GbDateTime start = GbDateTime.parseCivil("2026-01-31");
        GbDateTime finish = GbDateTime.parseCivil("2026-03-31");

        GbNumber act360 = Finance.yearFraction(start, finish, "actual/360");
        GbNumber act365 = Finance.yearFraction(start, finish, "actual/365");
        GbNumber actAct = Finance.yearFraction(start, finish, "actual/actual");
        GbNumber thirty360 = Finance.yearFraction(start, finish, "30/360");

        GbPrint.print("31 Jan 2026 to 31 Mar 2026 is 59 actual days");
        GbPrint.print("  actual/360:     " + GbPrint.format(act360.round(8)));
        GbPrint.print("  actual/365:     " + GbPrint.format(act365.round(8)));
        GbPrint.print("  actual/actual:  " + GbPrint.format(actAct.round(8)));
        GbPrint.print("  30/360:         " + GbPrint.format(thirty360.round(8)));

        Money balance = Money.of("USD", "1000000.00");
        GbNumber rate = GbNumber.parse("0.05");
        GbPrint.print("");
        GbPrint.print("interest at 5% on 1,000,000 for that period");
        GbPrint.print("  actual/360:     " + GbPrint.format(
                balance.multiply(rate.calculate(GbNumber.Operator.MULTIPLY, act360, code -> {}))));
        GbPrint.print("  30/360:         " + GbPrint.format(
                balance.multiply(rate.calculate(GbNumber.Operator.MULTIPLY, thirty360, code -> {}))));

        GbDateTime ly = GbDateTime.parseCivil("2024-01-01");
        GbDateTime ly2 = GbDateTime.parseCivil("2025-01-01");
        GbPrint.print("");
        GbPrint.print("2024 (a leap year) under actual/actual: "
                + GbPrint.format(Finance.yearFraction(ly, ly2, "actual/actual")));
        GbPrint.print("  the same span under actual/365:      "
                + GbPrint.format(Finance.yearFraction(ly, ly2, "actual/365").round(8)));
    }
}
