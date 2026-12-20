package org.gbasic.migration.examples.lending_cookbook;

import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Lending;

/** Converted from examples/lending_cookbook/01_a_loan.bas. */
public final class Example01ALoan {
    private Example01ALoan() {}

    public static void main(String[] args) {
        var l = loan("amortized", "fees_interest_principal");
        GbPrint.print("annual rate:       " + GbPrint.format(l.get("rate")));
        GbPrint.print("periods per year:  " + GbPrint.format(l.get("periods_per_year")));
        GbPrint.print("period rate:       " + Lending.periodRate(l));
        GbPrint.print("scheduled payment: " + Lending.payment(l));

        var rows = Lending.schedule(l);
        GbPrint.print("");
        GbPrint.print("first payment:  interest " + rows.get(0).interest());
        GbPrint.print("                principal " + rows.get(0).principal());
        GbPrint.print("last payment:   interest " + rows.get(11).interest());
        GbPrint.print("                principal " + rows.get(11).principal());
        GbPrint.print("final balance:  " + rows.get(11).balance());

        try {
            loanWithoutBasis();
        } catch (GbRuntimeException error) {
            GbPrint.print("");
            GbPrint.print("refused: " + error.getMessage());
        }
    }

    static Map<String, Object> loanWithoutBasis() {
        return Lending.loan(Map.of("principal", usd("10000.00"), "rate", GbNumber.parse("0.12"),
                "term", GbNumber.integer(12), "opened", date("2026-01-01"),
                "waterfall", "fees_interest_principal", "day_count", "actual/365"));
    }

    static Map<String, Object> loan(String basis, String waterfall) {
        return Lending.loan(Map.of("principal", usd("10000.00"), "rate", GbNumber.parse("0.12"),
                "term", GbNumber.integer(12), "opened", date("2026-01-01"),
                "basis", basis, "waterfall", waterfall, "day_count", "actual/365"));
    }

    static Map<String, Object> event(String on, String kind, String amount) {
        return Map.of("on", date(on), "kind", kind, "amount", usd(amount));
    }

    static GbDateTime date(String value) {
        return GbDateTime.parseCivil(value);
    }

    static Money usd(String amount) {
        return Money.of("USD", amount);
    }
}
