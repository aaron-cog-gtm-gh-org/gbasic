package org.gbasic.migration.examples.finance_cookbook;

import java.util.List;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

/** Converted from examples/finance_cookbook/05_is_it_worth_it.bas. */
public final class Example05IsItWorthIt {
    private Example05IsItWorthIt() {}

    public static void main(String[] args) {
        Money spent = Money.of("USD", "-50000.00");
        Money saved = Money.of("USD", "15000.00");
        List<Money> flows = List.of(spent, saved, saved, saved, saved, saved);
        List<Money> later = List.of(saved, saved, saved, saved, saved);

        GbNumber tenPercent = GbNumber.parse("0.10");
        Money pvAt10 = Finance.npv(tenPercent, later);
        GbPrint.print("savings are worth today: " + GbPrint.format(pvAt10));
        GbPrint.print("the machine costs:       " + GbPrint.format(spent.multiply(GbNumber.integer(-1))));
        GbPrint.print("net at 10%:              " + GbPrint.format(pvAt10.add(spent)));

        GbNumber irr = Finance.irr(flows);
        GbNumber irrPercent = irr.calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(100), code -> {});
        GbPrint.print("");
        GbPrint.print("internal rate of return: " + GbPrint.format(irrPercent.round(2)) + "%");

        GbPrint.print("");
        GbPrint.print("net at 5%:  " + GbPrint.format(Finance.npv(GbNumber.parse("0.05"), later).add(spent)));
        GbPrint.print("net at 20%: " + GbPrint.format(Finance.npv(GbNumber.parse("0.20"), later).add(spent)));

        GbPrint.print("");
        GbPrint.print("worth doing at a 10% cost of capital: "
                + GbPrint.format(irr.compare(tenPercent) == GbNumber.Order.GREATER));
        GbPrint.print("worth doing at 20%:                   "
                + GbPrint.format(irr.compare(GbNumber.parse("0.20")) == GbNumber.Order.GREATER));
    }
}
