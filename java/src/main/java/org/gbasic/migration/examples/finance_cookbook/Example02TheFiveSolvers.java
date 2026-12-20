package org.gbasic.migration.examples.finance_cookbook;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

/** Converted from examples/finance_cookbook/02_the_five_solvers.bas. */
public final class Example02TheFiveSolvers {
    private Example02TheFiveSolvers() {}

    public static void main(String[] args) {
        Money principal = Money.of("USD", "250000.00");
        GbNumber monthly = Finance.periodic(GbNumber.parse("0.06"), GbNumber.integer(12));

        Money payment = Finance.pmt(monthly, GbNumber.integer(360), principal);
        GbPrint.print("payment for 250,000 over 360:   " + GbPrint.format(payment));

        GbNumber recovered = Finance.rate(GbNumber.integer(360), payment, principal);
        GbNumber annualized = recovered.calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(12), code -> {});
        GbPrint.print("rate recovered from it (x12):   " + GbPrint.format(annualized.round(6)));

        GbNumber periods = Finance.nper(monthly, payment, principal);
        GbPrint.print("periods at that payment:        " + GbPrint.format(periods.round(2)));

        Money presentValue = Finance.pv(monthly, GbNumber.integer(360), payment);
        GbPrint.print("present value of the payments:  " + GbPrint.format(presentValue));

        Money saving = Money.of("USD", "-500.00");
        GbPrint.print("");
        GbPrint.print("500/month for 10 years at 6%:   "
                + GbPrint.format(Finance.fv(monthly, GbNumber.integer(120), saving)));
    }
}
