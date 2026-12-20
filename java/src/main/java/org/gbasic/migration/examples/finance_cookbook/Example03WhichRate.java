package org.gbasic.migration.examples.finance_cookbook;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Finance;

/** Converted from examples/finance_cookbook/03_which_rate.bas. */
public final class Example03WhichRate {
    private Example03WhichRate() {}

    public static void main(String[] args) {
        GbNumber quoted = GbNumber.parse("0.12");
        GbNumber monthlyEffective = Finance.effective(quoted, GbNumber.integer(12));
        GbNumber difference = monthlyEffective.calculate(GbNumber.Operator.SUBTRACT, quoted, code -> {});

        GbPrint.print("quoted (nominal, monthly):  " + GbPrint.format(quoted));
        GbPrint.print("  one month of it:          "
                + GbPrint.format(Finance.periodic(quoted, GbNumber.integer(12))));
        GbPrint.print("  what it actually earns:   " + GbPrint.format(monthlyEffective.round(6)));
        GbPrint.print("  the difference:           " + GbPrint.format(difference.round(6)));

        GbPrint.print("");
        GbPrint.print("the same 12% nominal, compounded");
        GbPrint.print("  yearly:     "
                + GbPrint.format(Finance.effective(quoted, GbNumber.integer(1)).round(6)));
        GbPrint.print("  quarterly:  "
                + GbPrint.format(Finance.effective(quoted, GbNumber.integer(4)).round(6)));
        GbPrint.print("  monthly:    " + GbPrint.format(monthlyEffective.round(6)));
        GbPrint.print("  daily:      "
                + GbPrint.format(Finance.effective(quoted, GbNumber.integer(365)).round(6)));

        GbPrint.print("");
        GbNumber apy = GbNumber.parse("0.05");
        GbNumber nominalRate = Finance.nominal(apy, GbNumber.integer(12));
        GbPrint.print("an advertised APY of 5% is a nominal rate of");
        GbPrint.print("  " + GbPrint.format(nominalRate.round(6)) + " compounded monthly");
        GbPrint.print("  back to APY: "
                + GbPrint.format(Finance.effective(nominalRate, GbNumber.integer(12)).round(6)));
    }
}
