package org.gbasic.migration.examples.lending_cookbook;

import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.event;
import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.loan;
import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.usd;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Lending;

/** Converted from examples/lending_cookbook/02_servicing.bas. */
public final class Example02Servicing {
    private Example02Servicing() {}

    public static void main(String[] args) {
        var events = List.of(
                event("2026-02-01", "payment", "888.49"),
                event("2026-03-15", "fee", "25.00"),
                event("2026-03-15", "payment", "888.49"),
                event("2026-04-01", "payment", "400.00"),
                event("2026-05-01", "payment", "1400.00"));
        var state = Lending.apply(loan("amortized", "fees_interest_principal"), events, true);

        GbPrint.print("date         event         balance     owed interest   fees");
        for (Object row : (List<?>) state.get("history")) {
            var history = (Map<?, ?>) row;
            var on = ((GbDateTime) history.get("on")).value();
            GbPrint.print(on.getYear() + "-" + pad(on.getMonthValue()) + "-" + pad(on.getDayOfMonth())
                    + "   " + fill(GbPrint.format(history.get("kind")), 12)
                    + "  " + fill(GbPrint.format(history.get("balance")), 10)
                    + "  " + fill(GbPrint.format(history.get("accrued")), 8)
                    + "     " + GbPrint.format(history.get("fees_due")));
        }

        var principal = (Money) state.get("paid_principal");
        var interest = (Money) state.get("paid_interest");
        var fees = (Money) state.get("paid_fees");
        GbPrint.print("");
        GbPrint.print("principal repaid:  " + principal);
        GbPrint.print("interest paid:     " + interest);
        GbPrint.print("fees paid:         " + fees);
        GbPrint.print("still owed:        " + GbPrint.format(state.get("balance")));

        Money received = usd("0.00");
        for (var event : events) {
            if ("payment".equals(event.get("kind"))) {
                received = received.add((Money) event.get("amount"));
            }
        }
        Money accountedFor = principal.add(interest).add(fees);
        GbPrint.print("");
        GbPrint.print("received:          " + received);
        GbPrint.print("accounted for:     " + accountedFor);
        GbPrint.print("nothing lost:      " + (received.compareTo(accountedFor) == 0));
    }

    static String pad(int n) {
        return n < 10 ? "0" + n : Integer.toString(n);
    }

    static String fill(String text, int width) {
        return text + " ".repeat(Math.max(0, width - text.codePointCount(0, text.length())));
    }
}
