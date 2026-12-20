package org.gbasic.migration.examples.lending_cookbook;

import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.event;
import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.loan;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Lending;

/** Converted from examples/lending_cookbook/04_the_waterfall.bas. */
public final class Example04TheWaterfall {
    private Example04TheWaterfall() {}

    public static void main(String[] args) {
        var fip = loan("amortized", "fees_interest_principal");
        var ipf = loan("amortized", "interest_principal_fees");
        var events = List.of(event("2026-01-15", "fee", "50.00"), event("2026-02-01", "payment", "120.00"));
        var a = Lending.apply(fip, events, false);
        var b = Lending.apply(ipf, events, false);

        GbPrint.print("fees_interest_principal — the fee is taken first");
        printAllocation(a);
        GbPrint.print("");
        GbPrint.print("interest_principal_fees — interest is taken first, the fee waits");
        printAllocation(b);
        GbPrint.print("");
        GbPrint.print("same money received either way:   " + (totalPaid(a).compareTo(totalPaid(b)) == 0));
        GbPrint.print("different place on the balance:   "
                + (((Money) a.get("balance")).compareTo((Money) b.get("balance")) != 0));

        try {
            applyOverpayment(fip);
        } catch (GbRuntimeException error) {
            GbPrint.print("");
            GbPrint.print("refused: " + error.getMessage());
        }
    }

    static void applyOverpayment(Map<String, Object> loan) {
        Lending.apply(loan, List.of(event("2026-02-01", "payment", "99999.00")), false);
    }

    private static void printAllocation(Map<String, Object> state) {
        GbPrint.print("  to fees:       " + GbPrint.format(state.get("paid_fees")));
        GbPrint.print("  to interest:   " + GbPrint.format(state.get("paid_interest")));
        GbPrint.print("  to principal:  " + GbPrint.format(state.get("paid_principal")));
        GbPrint.print("  still owed:    interest " + GbPrint.format(state.get("accrued"))
                + ", fees " + GbPrint.format(state.get("fees_due")));
    }

    private static Money totalPaid(Map<String, Object> state) {
        return ((Money) state.get("paid_fees")).add((Money) state.get("paid_interest"))
                .add((Money) state.get("paid_principal"));
    }
}
