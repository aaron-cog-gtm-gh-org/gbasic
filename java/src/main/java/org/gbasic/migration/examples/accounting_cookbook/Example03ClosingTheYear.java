package org.gbasic.migration.examples.accounting_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Accounting;
import org.gbasic.migration.stdlib.Accounting.Account;
import org.gbasic.migration.stdlib.Accounting.BalanceSheet;
import org.gbasic.migration.stdlib.Accounting.Ledger;

/** Converted from examples/accounting_cookbook/03_closing_the_year.bas. */
public final class Example03ClosingTheYear {
    private Example03ClosingTheYear() {}

    public static void main(String[] args) {
        Map<String, Account> books = chart();
        Ledger ledger = april(books);
        BalanceSheet before = Accounting.balanceSheet(books, ledger, null);
        GbPrint.print("before closing");
        GbPrint.print("  equity:   " + GbPrint.format(before.equity()));
        GbPrint.print("  earnings: " + GbPrint.format(before.earnings()));

        GbDateTime endOfMonth = GbDateTime.parseCivil("2026-04-30");
        Ledger closed = Accounting.close(books, ledger, endOfMonth, "3000");
        BalanceSheet after = Accounting.balanceSheet(books, closed, null);
        GbPrint.print("");
        GbPrint.print("after closing");
        GbPrint.print("  equity:   " + GbPrint.format(after.equity()) + "   <- the earnings moved here");
        GbPrint.print("  earnings: " + GbPrint.format(after.earnings()));
        GbPrint.print("  assets unchanged: " + GbPrint.format(after.assets().equals(before.assets())));
        GbPrint.print("  still balances:   " + GbPrint.format(after.balanced()));

        try {
            Accounting.close(books, closed, endOfMonth, "3000");
        } catch (IllegalArgumentException error) {
            GbPrint.print("");
            GbPrint.print("closing again: " + error.getMessage());
        }

        try {
            simple(closed, books, "15", "Forgotten invoice", "1000", "4000", "500.00");
        } catch (IllegalArgumentException error) {
            GbPrint.print("backdating:    " + error.getMessage());
        }

        Ledger onward = postMayFee(books, closed);
        GbPrint.print("");
        GbPrint.print("May still posts: " + (onward.entries().size() - closed.entries().size()) + " new entry");
    }

    static Map<String, Account> chart() {
        return Accounting.chart(List.of(
                Map.of("code", "1000", "name", "Cash", "kind", "asset"),
                Map.of("code", "3000", "name", "Capital", "kind", "equity"),
                Map.of("code", "4000", "name", "Fees", "kind", "revenue"),
                Map.of("code", "5100", "name", "Rent", "kind", "expense")));
    }

    static Ledger april(Map<String, Account> books) {
        Ledger ledger = Accounting.ledger();
        ledger = simple(ledger, books, "02", "Capital", "1000", "3000", "5000.00");
        ledger = simple(ledger, books, "09", "A fee", "1000", "4000", "3000.00");
        return simple(ledger, books, "20", "The rent", "5100", "1000", "1200.00");
    }

    static Ledger simple(Ledger ledger, Map<String, Account> books, String day,
                         String memo, String debit, String credit, String amount) {
        GbDateTime when = GbDateTime.parseCivil("2026-04-" + day);
        Money money = Money.of("USD", amount);
        return Accounting.post(ledger, Accounting.entry(books, when, memo, List.of(
                Map.of("account", debit, "debit", money), Map.of("account", credit, "credit", money))));
    }

    static Ledger postMayFee(Map<String, Account> books, Ledger closed) {
        GbDateTime may = GbDateTime.parseCivil("2026-05-03");
        Money money = Money.of("USD", "750.00");
        return Accounting.post(closed, Accounting.entry(books, may, "May fee", List.of(
                Map.of("account", "1000", "debit", money), Map.of("account", "4000", "credit", money))));
    }
}
