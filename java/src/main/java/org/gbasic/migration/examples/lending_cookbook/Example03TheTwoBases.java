package org.gbasic.migration.examples.lending_cookbook;

import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.event;
import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.loan;

import java.util.List;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Lending;

/** Converted from examples/lending_cookbook/03_the_two_bases.bas. */
public final class Example03TheTwoBases {
    private Example03TheTwoBases() {}

    public static void main(String[] args) {
        var amort = loan("amortized", "fees_interest_principal");
        var daily = loan("daily_simple", "fees_interest_principal");
        var onTime = List.of(event("2026-02-01", "payment", "888.49"));
        var early = List.of(event("2026-01-27", "payment", "888.49"));
        var a1 = Lending.apply(amort, onTime, false);
        var d1 = Lending.apply(daily, onTime, false);
        var amortInterest = (Money) a1.get("paid_interest");
        var dailyInterest = (Money) d1.get("paid_interest");
        GbPrint.print("one payment, on the due date (31 days after origination)");
        GbPrint.print("  amortized      interest " + amortInterest);
        GbPrint.print("  daily_simple   interest " + dailyInterest);
        GbPrint.print("  daily-simple charges for the 31st day too, so it is dearer by "
                + dailyInterest.subtract(amortInterest));

        var a2 = Lending.apply(amort, early, false);
        var d2 = Lending.apply(daily, early, false);
        var earlyDailyInterest = (Money) d2.get("paid_interest");
        GbPrint.print("");
        GbPrint.print("the same payment five days early (26 days after origination)");
        GbPrint.print("  amortized      interest " + GbPrint.format(a2.get("paid_interest")));
        GbPrint.print("  daily_simple   interest " + earlyDailyInterest);
        GbPrint.print("");
        GbPrint.print("paying early saves interest on a daily-simple loan: "
                + (earlyDailyInterest.compareTo(dailyInterest) < 0));
        GbPrint.print("on an amortized loan the interest arrives with the period, not the day.");

        var amortBalance = (Money) a1.get("balance");
        var dailyBalance = (Money) d1.get("balance");
        GbPrint.print("");
        GbPrint.print("balance after the on-time payment");
        GbPrint.print("  amortized     " + amortBalance);
        GbPrint.print("  daily_simple  " + dailyBalance);
        GbPrint.print("  the two bases differ: " + (amortBalance.compareTo(dailyBalance) != 0));
    }
}
