package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.stdlib.Accounting.*;
import static org.junit.jupiter.api.Assertions.*;

class AccountingTest {
    @Test
    void normalSideRejectsAnUnrecognizedAccountKind() {
        assertEquals("accounting: unknown account kind 'equities'",
                assertThrows(IllegalArgumentException.class, () -> normalSide("equities")).getMessage());
    }

    private static final GbDateTime FIRST = day("2026-03-01");
    private static final GbDateTime SECOND = day("2026-03-02");
    private static final Map<String, Account> BOOKS = chart(List.of(
            account("C", "asset"), account("E", "equity"), account("R", "revenue"),
            account("X", "expense"), account("L", "liability")));

    @Test
    void v01_cookbookFirstEntries() throws IOException {
        GoldenTestSupport.assertStdout("examples/accounting_cookbook/01_first_entries.bas", args -> {
            var books = chart(List.of(
                    Map.of("code", "1000", "name", "Cash", "kind", "asset"),
                    Map.of("code", "3000", "name", "Capital", "kind", "equity"),
                    Map.of("code", "4000", "name", "Fees", "kind", "revenue"),
                    Map.of("code", "5100", "name", "Rent", "kind", "expense")));
            Account cash = books.get("1000");
            Account fees = books.get("4000");
            GbPrint.print("cash is a  " + cash.kind() + ", normally " + cash.side());
            GbPrint.print("fees are a " + fees.kind() + ", normally " + fees.side());
            Ledger lg = post(ledger(), entry(books, FIRST, "Owner puts money in", List.of(
                    Map.of("account", "1000", "debit", usd("5000.00")),
                    Map.of("account", "3000", "credit", usd("5000.00")))));
            GbPrint.print("");
            GbPrint.print("entries posted: " + lg.entries().size());
            var problem = assertThrows(IllegalArgumentException.class,
                    () -> entry(books, FIRST, "Typo", List.of(
                            Map.of("account", "1000", "debit", usd("5000.00")),
                            Map.of("account", "3000", "credit", usd("4000.00")))));
            GbPrint.print("");
            GbPrint.print("refused: " + problem.getMessage());
        });
    }

    @Test
    void v02_chartValidationOrderAndNormalSides() {
        // stdlib/accounting.bas:24–71
        assertEquals(List.of("debit", "debit", "credit", "credit", "credit"),
                List.of("asset", "expense", "liability", "equity", "revenue").stream()
                        .map(Accounting::normalSide).toList());
        refusal("accounting: unknown account kind 'other'", () -> normalSide("other"));
        refusal("accounting.chart expects a non-empty array of accounts", () -> chart(List.of()));
        refusal("accounting.chart expects every account to be a record", () -> chart(List.of("A")));
        refusal("accounting.chart: every account needs a non-empty code", () -> chart(List.of(account("", "asset"))));
        refusal("accounting.chart: account A needs a name", () -> chart(List.of(Map.of("code", "A"))));
        refusal("accounting.chart: account A needs a kind of asset, liability, equity, revenue or expense",
                () -> chart(List.of(Map.of("code", "A", "name", "Name"))));
        refusal("accounting.chart: duplicate account code A",
                () -> chart(List.of(account("A", "asset"), account("A", "asset"))));
        assertEquals(List.of("C", "E", "R", "X", "L"), List.copyOf(BOOKS.keySet()));
    }

    @Test
    void v03_entryValidationAndPerCurrencyBalance() {
        // stdlib/accounting.bas:79–158
        refusal("accounting.entry expects a date", () -> entry(BOOKS, "2026-03-01", "", List.of()));
        refusal("accounting.entry expects at least two lines", () -> entry(BOOKS, FIRST, "", List.of()));
        var goodLine = line("E", "credit", "2");
        refusal("accounting.entry: line 1 must be a record",
                () -> entry(BOOKS, FIRST, "", List.of("not a record", goodLine)));
        refusal("accounting.entry: line 2 has no account",
                () -> entry(BOOKS, FIRST, "", List.of(goodLine, Map.of())));
        refusal("accounting.entry: line 1 names account BAD, which is not in the chart",
                () -> entry(BOOKS, FIRST, "", List.of(line("BAD", "debit", "2"), goodLine)));
        refusal("accounting.entry: line 1 has both a debit and a credit",
                () -> entry(BOOKS, FIRST, "", List.of(Map.of("account", "C", "debit", usd("2"), "credit", usd("2")), goodLine)));
        refusal("accounting.entry: line 1 has neither a debit nor a credit",
                () -> entry(BOOKS, FIRST, "", List.of(Map.of("account", "C"), goodLine)));
        refusal("accounting.entry: line 1 needs a money amount",
                () -> entry(BOOKS, FIRST, "", List.of(Map.of("account", "C", "debit", GbPrint.Missing.NOTHING), goodLine)));
        Entry negative = transfer("C", "E", "-2", FIRST);
        assertEquals(List.of(new Line("C", usd("-2"), "USD", "debit"),
                new Line("E", usd("2"), "USD", "credit")), negative.lines());
        Money euro = Money.of("EUR", "2");
        var euroCredit = Map.of("account", "R", "credit", euro);
        var euroDebit = Map.of("account", "X", "debit", euro);
        assertEquals(4, entry(BOOKS, FIRST, "", List.of(line("C", "debit", "2"),
                goodLine, euroDebit, euroCredit)).lines().size());
        refusal("accounting.entry does not balance in USD: debits minus credits is 2.00",
                () -> entry(BOOKS, FIRST, "", List.of(line("C", "debit", "2"), euroCredit)));
    }

    @Test
    void v04_cutoffsSignsReportsAndPostValueSemantics() {
        // stdlib/accounting.bas:162–293
        Ledger empty = ledger();
        Entry seed = transfer("C", "E", "50", FIRST);
        refusal("accounting.post expects a ledger from accounting.ledger()", () -> post("", seed));
        refusal("accounting.post expects an entry from accounting.entry()", () -> post(empty, ""));
        Ledger lg = business();
        assertEquals(List.of(), empty.entries());
        assertNull(empty.closedThrough());
        assertEquals(Map.of("C", usd("50"), "E", usd("-50")), balances(lg, FIRST));
        assertEquals(Map.of(), balances(empty, null));
        TrialBalance tb = trialBalance(lg);
        assertEquals(List.of("C", "E", "L", "R", "X"), tb.rows().stream().map(TrialRow::account).toList());
        assertEquals(new TrialRow("C", usd("59"), usd("0")), tb.rows().get(0));
        assertEquals(new TrialRow("E", usd("0"), usd("50")), tb.rows().get(1));
        assertEquals(usd("63"), tb.debits());
        assertEquals(usd("63"), tb.credits());
        assertTrue(tb.balanced());
        assertEquals(new BalanceSheet(usd("59"), usd("3"), usd("50"), usd("6"), true),
                balanceSheet(BOOKS, lg, SECOND));
        assertEquals(new BalanceSheet(usd("0"), usd("0"), usd("0"), usd("0"), true),
                balanceSheet(Map.of(), lg, SECOND));
        assertEquals(new IncomeStatement(usd("10"), usd("4"), usd("6")),
                incomeStatement(BOOKS, lg, SECOND, SECOND));
        assertEquals(new IncomeStatement(usd("0"), usd("0"), usd("0")),
                incomeStatement(BOOKS, lg, SECOND, FIRST));
    }

    @Test
    void v05_closeTransfersBothSignsAndSealsThroughDate() {
        // stdlib/accounting.bas:185–192,303–345
        Ledger lg = business();
        refusal("accounting: an empty ledger has nothing to report", () -> close(BOOKS, ledger(), FIRST, "BAD"));
        refusal("accounting.close: BAD is not in the chart", () -> close(BOOKS, lg, SECOND, "BAD"));
        refusal("accounting.close: C is of kind asset, not equity", () -> close(BOOKS, lg, SECOND, "C"));
        refusal("accounting.close: nothing to close in that period", () -> close(BOOKS, lg, FIRST, "E"));
        Ledger closed = close(BOOKS, lg, SECOND, "E");
        assertNull(lg.closedThrough());
        assertEquals(4, lg.entries().size());
        assertEquals(SECOND, closed.closedThrough());
        assertEquals(new Entry(SECOND, "Closing entry", List.of(new Line("R", usd("10"), "USD", "debit"),
                new Line("X", usd("-4"), "USD", "credit"), new Line("E", usd("-6"), "USD", "credit"))),
                closed.entries().get(4));
        assertEquals(new TrialRow("R", usd("0"), usd("0")), trialBalance(closed).rows().get(3));
        refusal("accounting.close: the period through 2026-03-02 is already closed",
                () -> close(BOOKS, closed, SECOND, "E"));
        refusal("accounting.close: nothing to close in that period",
                () -> close(BOOKS, closed, day("2026-03-03"), "E"));
        refusal("accounting.post: the period through 2026-03-02 is closed; an entry dated 2026-03-02 cannot be added",
                () -> post(closed, transfer("C", "R", "1", SECOND)));
        assertEquals(6, post(closed, transfer("C", "R", "1", day("2026-03-03"))).entries().size());
        for (String income : List.of("3", "2")) {
            Ledger net = post(post(ledger(), transfer("C", "R", income, FIRST)), transfer("X", "C", "3", FIRST));
            var equityLine = close(BOOKS, net, FIRST, "E").entries().get(2).lines().get(2);
            assertEquals(new Line("E", usd(income.equals("3") ? "0" : "1"), "USD", "debit"), equityLine);
        }
    }

    private static Ledger business() {
        return post(post(post(post(ledger(), transfer("C", "E", "50", FIRST)),
                transfer("C", "R", "10", SECOND)), transfer("X", "C", "4", SECOND)), transfer("C", "L", "3", SECOND));
    }

    private static GbDateTime day(String iso) {
        return GbDateTime.date(LocalDate.parse(iso), GbDateTime.Precision.DAY);
    }

    private static Money usd(String amount) {
        return Money.of("USD", amount);
    }

    private static Map<String, Object> account(String code, String kind) {
        return Map.of("code", code, "name", code, "kind", kind);
    }

    private static Map<String, Object> line(String code, String side, String amount) {
        return Map.of("account", code, side, usd(amount));
    }

    private static Entry transfer(String debit, String credit, String amount, GbDateTime date) {
        return entry(BOOKS, date, "", List.of(line(debit, "debit", amount), line(credit, "credit", amount)));
    }

    private static void refusal(String message, Executable body) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, body).getMessage());
    }
}
