package org.gbasic.migration.examples.lending_cookbook;

import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.event;
import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.loan;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Accounting;
import org.gbasic.migration.stdlib.Lending;

/** Converted from examples/lending_cookbook/07_to_the_ledger.bas. */
public final class Example07ToTheLedger {
    private Example07ToTheLedger() {}

    public static void main(String[] args) {
        var books = chart();
        var l = loan("amortized", "fees_interest_principal");
        var events = new ArrayList<Map<String, Object>>();
        for (int month = 2; month <= 12; month++) {
            events.add(event("2026-" + Example02Servicing.pad(month) + "-01", "payment", "888.49"));
        }

        var entries = Lending.entries(books, l, events, accounts());
        var ledger = postEntries(Accounting.ledger(), entries);
        GbPrint.print("entries emitted: " + entries.size());
        GbPrint.print("  one advance at origination, plus one per payment received.");

        var balances = Accounting.balances(ledger, null);
        var sheet = Accounting.balanceSheet(books, ledger, null);
        var serviced = Lending.apply(l, events, false);
        var receivable = balances.get("1200");
        var servicingBalance = (Money) serviced.get("balance");
        GbPrint.print("");
        GbPrint.print("loans receivable on the books:  " + receivable);
        GbPrint.print("servicing balance on the loan:  " + servicingBalance);
        GbPrint.print("they agree:                     " + (receivable.compareTo(servicingBalance) == 0));

        var recognized = balances.get("4100").multiply(GbNumber.integer(-1));
        var collected = (Money) serviced.get("paid_interest");
        GbPrint.print("");
        GbPrint.print("interest income recognised:     " + recognized);
        GbPrint.print("interest actually collected:    " + collected);
        GbPrint.print("they agree:                     " + (recognized.compareTo(collected) == 0));
        GbPrint.print("");
        GbPrint.print("and the ledger balances:        " + sheet.balanced());
    }

    static Map<String, Accounting.Account> chart() {
        return Accounting.chart(List.of(
                Map.of("code", "1000", "name", "Cash", "kind", "asset"),
                Map.of("code", "1200", "name", "Loans receivable", "kind", "asset"),
                Map.of("code", "4100", "name", "Interest income", "kind", "revenue"),
                Map.of("code", "4200", "name", "Fee income", "kind", "revenue")));
    }

    static Map<String, Object> accounts() {
        return Map.of("receivable", "1200", "cash", "1000", "interest_income", "4100", "fee_income", "4200");
    }

    static Accounting.Ledger postEntries(Accounting.Ledger ledger, List<Accounting.Entry> entries) {
        for (var entry : entries) {
            ledger = Accounting.post(ledger, entry);
        }
        return ledger;
    }
}
