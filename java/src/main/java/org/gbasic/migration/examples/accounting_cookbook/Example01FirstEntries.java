package org.gbasic.migration.examples.accounting_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Accounting;
import org.gbasic.migration.stdlib.Accounting.Account;
import org.gbasic.migration.stdlib.Accounting.Ledger;

/** Converted from examples/accounting_cookbook/01_first_entries.bas. */
public final class Example01FirstEntries {
    private Example01FirstEntries() {}

    public static void main(String[] args) {
        Map<String, Account> books = chart();
        GbPrint.print("cash is a  " + books.get("1000").kind() + ", normally " + books.get("1000").side());
        GbPrint.print("fees are a " + books.get("4000").kind() + ", normally " + books.get("4000").side());

        GbDateTime day1 = GbDateTime.parseCivil("2026-03-01");
        Money seed = Money.of("USD", "5000.00");
        Ledger ledger = postCapital(Accounting.ledger(), books, day1, seed);
        GbPrint.print("");
        GbPrint.print("entries posted: " + ledger.entries().size());

        Money shortCredit = Money.of("USD", "4000.00");
        try {
            Accounting.entry(books, day1, "Typo", List.of(
                    Map.of("account", "1000", "debit", seed),
                    Map.of("account", "3000", "credit", shortCredit)));
        } catch (IllegalArgumentException error) {
            GbPrint.print("");
            GbPrint.print("refused: " + error.getMessage());
        }
    }

    static Map<String, Account> chart() {
        return Accounting.chart(List.of(
                Map.of("code", "1000", "name", "Cash", "kind", "asset"),
                Map.of("code", "3000", "name", "Capital", "kind", "equity"),
                Map.of("code", "4000", "name", "Fees", "kind", "revenue"),
                Map.of("code", "5100", "name", "Rent", "kind", "expense")));
    }

    static Ledger postCapital(Ledger ledger, Map<String, Account> books, GbDateTime when, Money seed) {
        return Accounting.post(ledger, Accounting.entry(books, when, "Owner puts money in", List.of(
                Map.of("account", "1000", "debit", seed),
                Map.of("account", "3000", "credit", seed))));
    }
}
