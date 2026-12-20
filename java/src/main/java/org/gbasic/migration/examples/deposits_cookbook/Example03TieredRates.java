package org.gbasic.migration.examples.deposits_cookbook;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Deposits;
import org.gbasic.migration.stdlib.Finance;

/** Converted from examples/deposits_cookbook/03_tiered_rates.bas. */
public final class Example03TieredRates {
    private Example03TieredRates() {}

    public static void main(String[] args) {
        Money base = Money.of("USD", "0.00");
        Money mid = Money.of("USD", "10000.00");
        Money top = Money.of("USD", "50000.00");

        List<Map<String, Object>> tiers = List.of(
                tier(base, "0.01"),
                tier(mid, "0.03"),
                tier(top, "0.05"));

        Money small = Money.of("USD", "500.00");
        Money large = Money.of("USD", "60000.00");

        GbPrint.print("whole-balance mode — the balance finds its tier:");
        GbPrint.print("     500 earns " + GbPrint.format(Deposits.tieredRate(tiers, small, "whole")));
        GbPrint.print("  60,000 earns " + GbPrint.format(Deposits.tieredRate(tiers, large, "whole")));

        GbDateTime opened = GbDateTime.parseCivil("2026-01-01");
        GbDateTime oneYear = GbDateTime.parseCivil("2027-01-01");

        Object wholeRate = Deposits.tieredRate(tiers, large, "whole");
        Money wholeAmt = Finance.accrue(large, wholeRate, opened, oneYear, "actual/365");
        Money portioned = (Money) Deposits.tieredInterest(tiers, large, opened, oneYear, "actual/365");

        GbPrint.print("");
        GbPrint.print("a year on 60,000:");
        GbPrint.print("  whole    " + GbPrint.format(wholeAmt) + "   (all of it at 5%)");
        GbPrint.print("  portion  " + GbPrint.format(portioned) + "   (10,000 at 1%, 40,000 at 3%, 10,000 at 5%)");
        GbPrint.print("  the gap  " + GbPrint.format(wholeAmt.subtract(portioned)));

        Money sliceA = Money.of("USD", "10000.00");
        Money sliceB = Money.of("USD", "40000.00");
        Money sliceC = Money.of("USD", "10000.00");
        Money byHand = Finance.accrue(sliceA, GbNumber.parse("0.01"), opened, oneYear, "actual/365")
                .add(Finance.accrue(sliceB, GbNumber.parse("0.03"), opened, oneYear, "actual/365"))
                .add(Finance.accrue(sliceC, GbNumber.parse("0.05"), opened, oneYear, "actual/365"));
        GbPrint.print("");
        GbPrint.print("the slices, priced by hand: " + GbPrint.format(byHand));
        GbPrint.print("matches tiered_interest:    " + GbPrint.format(byHand.compareTo(portioned) == 0));

        try {
            Deposits.tieredRate(tiers, large, "portion");
        } catch (GbRuntimeException err) {
            GbPrint.print("");
            GbPrint.print("refused: " + err.getMessage());
        }
    }

    private static Map<String, Object> tier(Money from, String rate) {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("from", from);
        t.put("rate", GbNumber.parse(rate));
        return t;
    }
}
