package org.gbasic.migration.examples.finance_cookbook;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

/** Converted from examples/finance_cookbook/09_leases_and_balloons.bas. */
public final class Example09LeasesAndBalloons {
    private Example09LeasesAndBalloons() {}

    public static void main(String[] args) {
        GbNumber monthly = Finance.periodic(GbNumber.parse("0.06"), GbNumber.integer(12));
        Money principal = Money.of("USD", "250000.00");

        Money atEnd = Finance.pmt(monthly, GbNumber.integer(360), principal);
        Money atBegin = Finance.pmt(monthly, GbNumber.integer(360), principal, GbNumber.integer(0), "begin");
        GbPrint.print("paid in arrears: " + GbPrint.format(atEnd));
        GbPrint.print("paid in advance: " + GbPrint.format(atBegin));
        GbPrint.print("  smaller by:    " + GbPrint.format(atEnd.subtract(atBegin)));

        Money balloon = Money.of("USD", "-50000.00");
        GbPrint.print("");
        GbPrint.print("with 50,000 owing at the end: "
                + GbPrint.format(Finance.pmt(monthly, GbNumber.integer(360), principal, balloon)));
        GbPrint.print("  versus fully amortized:     " + GbPrint.format(atEnd));

        Money target = Money.of("USD", "100000.00");
        Money nothingNow = Money.of("USD", "0.00");
        GbPrint.print("");
        GbPrint.print("to reach 100,000 in 15 years at 6%:");
        GbPrint.print("  save each month: "
                + GbPrint.format(Finance.pmt(monthly, GbNumber.integer(180), nothingNow, target)));

        GbPrint.print("");
        Money fullForm = Finance.pmt(monthly, GbNumber.integer(360), principal, GbNumber.integer(0), "end");
        GbPrint.print("short form equals the full one: " + GbPrint.format(atEnd.equals(fullForm)));
    }
}
