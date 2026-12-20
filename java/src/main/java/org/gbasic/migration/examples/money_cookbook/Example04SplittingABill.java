package org.gbasic.migration.examples.money_cookbook;

import java.util.List;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

/** Converted from examples/money_cookbook/04_splitting_a_bill.bas. */
public final class Example04SplittingABill {
    private Example04SplittingABill() {}

    public static void main(String[] args) {
        Money bill = Money.of("USD", "100.00");

        List<Money> parts = bill.allocate(3);
        GbPrint.print("100.00 three ways: " + GbPrint.format(parts));

        Money total = Money.of("USD", "0.00");
        for (Money p : parts) {
            total = total.add(p);
        }
        GbPrint.print("  they sum to:     " + GbPrint.format(total));

        GbPrint.print("");
        List<Money> shares = bill.allocate(1, 1, 2);
        GbPrint.print("split 1:1:2      : " + GbPrint.format(shares));
        List<Money> awkward = bill.allocate(1, 1, 1, 1, 1, 1, 7);
        GbPrint.print("split six and one: " + GbPrint.format(awkward));
        Money t2 = Money.of("USD", "0.00");
        for (Money p : awkward) {
            t2 = t2.add(p);
        }
        GbPrint.print("  still exact:     " + GbPrint.format(t2.equals(bill)));

        GbPrint.print("");
        Money y = Money.of("JPY", "100");
        GbPrint.print("JPY 100 three ways: " + GbPrint.format(y.allocate(3)));
    }
}
