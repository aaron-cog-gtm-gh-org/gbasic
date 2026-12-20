package org.gbasic.migration.examples.finance_cookbook;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

/** Converted from examples/finance_cookbook/01_a_loan_payment.bas. */
public final class Example01ALoanPayment {
    private Example01ALoanPayment() {}

    public static void main(String[] args) {
        Money principal = Money.of("USD", "250000.00");
        GbNumber monthly = Finance.periodic(GbNumber.parse("0.06"), GbNumber.integer(12));
        Money payment = Finance.pmt(monthly, GbNumber.integer(360), principal);
        Money paidInTotal = payment.multiply(GbNumber.integer(360));
        Money interest = paidInTotal.add(principal);

        GbPrint.print("250,000 at 6% nominal over 30 years");
        GbPrint.print("  monthly payment: " + GbPrint.format(payment));
        GbPrint.print("  paid in total:   " + GbPrint.format(paidInTotal));
        GbPrint.print("  interest:        " + GbPrint.format(interest));
    }
}
