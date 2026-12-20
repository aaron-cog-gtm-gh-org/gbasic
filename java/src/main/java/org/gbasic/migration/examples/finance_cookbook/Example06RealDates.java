package org.gbasic.migration.examples.finance_cookbook;

import java.util.List;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

/** Converted from examples/finance_cookbook/06_real_dates.bas. */
public final class Example06RealDates {
    private Example06RealDates() {}

    public static void main(String[] args) {
        Money f0 = Money.of("USD", "-10000.00");
        Money f1 = Money.of("USD", "2750.00");
        Money f2 = Money.of("USD", "4250.00");
        Money f3 = Money.of("USD", "3250.00");
        Money f4 = Money.of("USD", "2750.00");

        GbDateTime t0 = GbDateTime.parseCivil("2008-01-01");
        GbDateTime t1 = GbDateTime.parseCivil("2008-03-01");
        GbDateTime t2 = GbDateTime.parseCivil("2008-10-30");
        GbDateTime t3 = GbDateTime.parseCivil("2009-02-15");
        GbDateTime t4 = GbDateTime.parseCivil("2009-04-01");

        List<Money> flows = List.of(f0, f1, f2, f3, f4);
        List<GbDateTime> when = List.of(t0, t1, t2, t3, t4);

        GbNumber xirr = Finance.xirr(flows, when);
        GbNumber xirrPercent = xirr.calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(100), code -> {});
        GbPrint.print("xirr:          " + GbPrint.format(xirrPercent.round(4)) + "%");
        GbPrint.print("xnpv at 9%:    " + GbPrint.format(Finance.xnpv(GbNumber.parse("0.09"), flows, when)));

        Money atRoot = Finance.xnpv(xirr, flows, when);
        GbPrint.print("xnpv at xirr:  " + GbPrint.format(atRoot) + "   <- zero, by definition");

        GbNumber evenIrr = Finance.irr(flows);
        GbNumber evenPercent = evenIrr.calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(100), code -> {});
        GbPrint.print("");
        GbPrint.print("as if evenly spaced: " + GbPrint.format(evenPercent.round(4)) + "%");
    }
}
