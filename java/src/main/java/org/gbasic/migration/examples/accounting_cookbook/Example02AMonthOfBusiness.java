package org.gbasic.migration.examples.accounting_cookbook;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Accounting;
import org.gbasic.migration.stdlib.Accounting.Account;
import org.gbasic.migration.stdlib.Accounting.BalanceSheet;
import org.gbasic.migration.stdlib.Accounting.IncomeStatement;
import org.gbasic.migration.stdlib.Accounting.Ledger;
import org.gbasic.migration.stdlib.Accounting.TrialBalance;

/** Converted from examples/accounting_cookbook/02_a_month_of_business.bas. */
public final class Example02AMonthOfBusiness {
    private Example02AMonthOfBusiness() {}

    public static void main(String[] args) {
        Map<String, Account> books = chart();
        Ledger ledger = january(books);

        Map<String, Money> balances = Accounting.balances(ledger, null);
        GbPrint.print("cash on hand:      " + GbPrint.format(balances.get("1000")));
        GbPrint.print("still owed to you: " + GbPrint.format(balances.get("1100")));
        GbPrint.print("equipment, net:    " + GbPrint.format(balances.get("1500")));

        TrialBalance trial = Accounting.trialBalance(ledger);
        GbPrint.print("");
        GbPrint.print("trial balance:  debits " + GbPrint.format(trial.debits())
                + "  credits " + GbPrint.format(trial.credits()));
        GbPrint.print("  balanced:     " + GbPrint.format(trial.balanced()));

        IncomeStatement income = Accounting.incomeStatement(books, ledger,
                GbDateTime.parseCivil("2026-01-01"), GbDateTime.parseCivil("2026-01-31"));
        GbPrint.print("");
        GbPrint.print("January");
        GbPrint.print("  revenue:    " + GbPrint.format(income.revenue()));
        GbPrint.print("  expenses:   " + GbPrint.format(income.expenses()));
        GbPrint.print("  net income: " + GbPrint.format(income.net()));

        BalanceSheet sheet = Accounting.balanceSheet(books, ledger, null);
        GbPrint.print("");
        GbPrint.print("  assets:      " + GbPrint.format(sheet.assets()));
        GbPrint.print("  liabilities: " + GbPrint.format(sheet.liabilities()));
        GbPrint.print("  equity:      " + GbPrint.format(sheet.equity()));
        GbPrint.print("  earnings:    " + GbPrint.format(sheet.earnings()) + "  (not yet closed)");
        GbPrint.print("  balances:    " + GbPrint.format(sheet.balanced()));
    }

    static Map<String, Account> chart() {
        return Accounting.chart(List.of(
                Map.of("code", "1000", "name", "Cash", "kind", "asset"),
                Map.of("code", "1100", "name", "Receivables", "kind", "asset"),
                Map.of("code", "1500", "name", "Equipment", "kind", "asset"),
                Map.of("code", "2000", "name", "Payables", "kind", "liability"),
                Map.of("code", "3000", "name", "Owner capital", "kind", "equity"),
                Map.of("code", "4000", "name", "Consulting fees", "kind", "revenue"),
                Map.of("code", "5100", "name", "Rent", "kind", "expense"),
                Map.of("code", "5200", "name", "Supplies", "kind", "expense"),
                Map.of("code", "5300", "name", "Wages", "kind", "expense"),
                Map.of("code", "5400", "name", "Depreciation", "kind", "expense")));
    }

    static Ledger january(Map<String, Account> books) {
        Ledger ledger = Accounting.ledger();
        ledger = simple(ledger, books, "01", "Owner capital", "1000", "3000", "20000.00");
        ledger = simple(ledger, books, "03", "Buy equipment", "1500", "1000", "6000.00");
        ledger = simple(ledger, books, "05", "Invoice a client", "1100", "4000", "12000.00");
        ledger = simple(ledger, books, "10", "Pay the rent", "5100", "1000", "2000.00");
        ledger = simple(ledger, books, "15", "Client pays part", "1000", "1100", "8000.00");
        ledger = simple(ledger, books, "18", "Supplies on credit", "5200", "2000", "1500.00");
        ledger = simple(ledger, books, "22", "Pay wages", "5300", "1000", "4500.00");
        ledger = simple(ledger, books, "25", "Pay the supplier", "2000", "1000", "1000.00");
        return simple(ledger, books, "31", "Depreciation", "5400", "1500", "100.00");
    }

    private static Ledger simple(Ledger ledger, Map<String, Account> books, String day,
                                 String memo, String debit, String credit, String amount) {
        GbDateTime when = GbDateTime.parseCivil("2026-01-" + day);
        Money money = Money.of("USD", amount);
        return Accounting.post(ledger, Accounting.entry(books, when, memo, List.of(
                Map.of("account", debit, "debit", money), Map.of("account", credit, "credit", money))));
    }
}
