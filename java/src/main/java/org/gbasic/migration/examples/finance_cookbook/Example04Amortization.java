package org.gbasic.migration.examples.finance_cookbook;

import java.util.List;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

/** Converted from examples/finance_cookbook/04_amortization.bas. */
public final class Example04Amortization {
    private Example04Amortization() {}

    public static void main(String[] args) {
        Money loan = Money.of("USD", "10000.00");
        List<Finance.Installment> rows = Finance.schedule(GbNumber.parse("0.005"), GbNumber.integer(12), loan);

        GbPrint.print("period  payment   interest  principal   balance");
        for (Finance.Installment row : rows) {
            GbPrint.print(GbPrint.format(row.period()) + "       " + GbPrint.format(row.payment())
                    + "   " + GbPrint.format(row.interest())
                    + "      " + GbPrint.format(row.principal())
                    + "    " + GbPrint.format(row.balance()));
        }

        Money zero = loan.multiply(GbNumber.integer(0));
        GbPrint.print("");
        GbPrint.print("final balance is exactly zero:   " + GbPrint.format(rows.get(11).balance().equals(zero)));

        Money totalPrincipal = zero;
        Money totalInterest = zero;
        for (Finance.Installment row : rows) {
            totalPrincipal = totalPrincipal.add(row.principal());
            totalInterest = totalInterest.add(row.interest());
        }
        GbPrint.print("principal parts sum to the loan: " + GbPrint.format(totalPrincipal.equals(loan)));
        GbPrint.print("total interest paid:             " + GbPrint.format(totalInterest));
    }
}
