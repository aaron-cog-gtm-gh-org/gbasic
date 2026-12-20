package org.gbasic.migration.examples.accounting_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Accounting;
import org.gbasic.migration.stdlib.Accounting.Account;

/** Converted from examples/accounting_cookbook/04_what_gets_refused.bas. */
public final class Example04WhatGetsRefused {
    private Example04WhatGetsRefused() {}

    public static void main(String[] args) {
        Map<String, Account> books = Accounting.chart(List.of(
                Map.of("code", "1000", "name", "Cash", "kind", "asset"),
                Map.of("code", "4000", "name", "Fees", "kind", "revenue")));
        GbDateTime when = GbDateTime.parseCivil("2026-05-01");
        Money amount = Money.of("USD", "100.00");
        Money other = Money.of("USD", "60.00");
        Money eur = Money.of("EUR", "100.00");

        Map<String, Object> debit = Map.of("account", "1000", "debit", amount);
        Map<String, Object> credit = Map.of("account", "4000", "credit", amount);

        showRefusal("unbalanced:", () -> Accounting.entry(books, when, "Off by forty", List.of(
                debit, Map.of("account", "4000", "credit", other))));
        showRefusal("account not in the chart:", () -> Accounting.entry(books, when, "Typo", List.of(
                Map.of("account", "1oo0", "debit", amount), credit)));
        showRefusal("a line with both sides:", () -> Accounting.entry(books, when, "Both", List.of(
                Map.of("account", "1000", "debit", amount, "credit", amount), credit)));
        showRefusal("a line with neither:", () -> Accounting.entry(books, when, "Neither", List.of(
                Map.of("account", "1000"), credit)));
        showRefusal("mixed currencies:", () -> Accounting.entry(books, when, "Mixed", List.of(
                debit, Map.of("account", "4000", "credit", eur))));
        showRefusal("duplicate account code:", () -> Accounting.chart(List.of(
                Map.of("code", "1000", "name", "A", "kind", "asset"),
                Map.of("code", "1000", "name", "B", "kind", "asset"))));

        Accounting.Entry good = Accounting.entry(books, when, "Fine", List.of(debit, credit));
        GbPrint.print("");
        GbPrint.print("and a correct entry is accepted: " + good.lines().size() + " lines");
    }

    private static void showRefusal(String label, Runnable statement) {
        // 04_what_gets_refused.bas:26–73 runs each statement before its unconditional prints.
        String message = "";
        try {
            statement.run();
        } catch (IllegalArgumentException error) {
            message = error.getMessage();
        }
        GbPrint.print(label);
        GbPrint.print("  " + message);
    }
}
