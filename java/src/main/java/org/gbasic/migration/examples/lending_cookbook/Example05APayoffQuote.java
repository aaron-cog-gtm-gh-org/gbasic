package org.gbasic.migration.examples.lending_cookbook;

import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.date;
import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.event;
import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.loan;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Lending;

/** Converted from examples/lending_cookbook/05_a_payoff_quote.bas. */
public final class Example05APayoffQuote {
    private Example05APayoffQuote() {}

    public static void main(String[] args) {
        var l = loan("daily_simple", "fees_interest_principal");
        var events = List.of(event("2026-02-01", "payment", "888.49"));
        var quote = Lending.payoff(l, events, date("2026-03-01"));
        var principal = (Money) quote.get("principal");
        var interest = (Money) quote.get("interest");
        var fees = (Money) quote.get("fees");
        var total = (Money) quote.get("total");
        var perDiem = (Money) quote.get("per_diem");
        GbPrint.print("payoff quote for 2026-03-01");
        GbPrint.print("  principal   " + principal);
        GbPrint.print("  interest    " + interest);
        GbPrint.print("  fees        " + fees);
        GbPrint.print("  total       " + total);
        GbPrint.print("  per diem    " + perDiem);
        GbPrint.print("");
        GbPrint.print("the parts are the total: ");
        GbPrint.print("  " + (total.compareTo(principal.add(interest).add(fees)) == 0));

        var later = Lending.payoff(l, events, date("2026-03-03"));
        var laterTotal = (Money) later.get("total");
        GbPrint.print("");
        GbPrint.print("two days later the total is " + laterTotal);
        GbPrint.print("  which is larger by         " + laterTotal.subtract(total));
        GbPrint.print("  and two per-diems are      " + perDiem.multiply(GbNumber.integer(2)));

        try {
            quoteBeforeLastEvent(l, events);
        } catch (GbRuntimeException error) {
            GbPrint.print("");
            GbPrint.print("refused: " + error.getMessage());
        }
    }

    static void quoteBeforeLastEvent(Map<String, Object> loan, List<Map<String, Object>> events) {
        Lending.payoff(loan, events, date("2026-01-10"));
    }
}
