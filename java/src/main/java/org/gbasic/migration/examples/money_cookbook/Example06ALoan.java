package org.gbasic.migration.examples.money_cookbook;

import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example06ALoan {
    private Example06ALoan() {}

    public static void main(String[] args) {
        var principal = Money.of("USD", "250000.00");
        var monthly = parse("0.06").divide(integer(12));
        var payment = Finance.pmt(monthly, integer(360), principal);
        print("250,000 at 6% over 30 years");
        print("  monthly payment: " + format(payment));
        print("  paid in total:   " + format(payment.multiply(integer(360))));

        print("");
        var rent = Money.of("USD", "-2500.00");
        print("a 5-year lease at 2,500/month, 6%/yr, is worth");
        print("  " + format(Finance.pv(monthly, integer(60), rent)) + " today");

        print("");
        var pay = Money.of("USD", "-2000.00");
        print("paying 2,000/month instead clears it in ");
        print("  " + format(Finance.nper(monthly, pay, principal).round(1)) + " months");
    }
}
