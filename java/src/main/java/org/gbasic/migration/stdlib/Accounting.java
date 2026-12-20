package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Accounting {
    private Accounting() {}

    public record Account(String code, String name, String kind, String side) {}
    public record Line(String account, Money amount, String currency, String side) {}
    public record Entry(GbDateTime date, Object memo, List<Line> lines) {
        public Entry {
            lines = List.copyOf(lines);
        }
    }
    public record Ledger(List<Entry> entries, GbDateTime closedThrough) {
        public Ledger {
            entries = List.copyOf(entries);
        }
    }
    public record TrialRow(String account, Money debit, Money credit) {}
    public record TrialBalance(List<TrialRow> rows, Money debits, Money credits, boolean balanced) {}
    public record BalanceSheet(Money assets, Money liabilities, Money equity, Money earnings, boolean balanced) {}
    public record IncomeStatement(Money revenue, Money expenses, Money net) {}

    private static boolean knownKind(Object kind) {
        return "asset".equals(kind) || "expense".equals(kind) || "liability".equals(kind)
                || "equity".equals(kind) || "revenue".equals(kind);
    }

    public static String normalSide(Object kind) {
        if ("asset".equals(kind) || "expense".equals(kind)) {
            return "debit";
        }
        if (knownKind(kind)) {
            return "credit";
        }
        throw refusal("accounting: unknown account kind '" + GbPrint.format(kind) + "'");
    }

    public static Map<String, Account> chart(Object accounts) {
        if (!(accounts instanceof List<?> rows) || rows.isEmpty()) {
            throw refusal("accounting.chart expects a non-empty array of accounts");
        }
        Map<String, Account> out = new LinkedHashMap<>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> account)) {
                throw refusal("accounting.chart expects every account to be a record");
            }
            if (!(account.get("code") instanceof String code) || code.isEmpty()) {
                throw refusal("accounting.chart: every account needs a non-empty code");
            }
            if (!(account.get("name") instanceof String name) || name.isEmpty()) {
                throw refusal("accounting.chart: account " + code + " needs a name");
            }
            if (!(account.get("kind") instanceof String kind) || !knownKind(kind)) {
                throw refusal("accounting.chart: account " + code
                        + " needs a kind of asset, liability, equity, revenue or expense");
            }
            if (out.containsKey(code)) {
                throw refusal("accounting.chart: duplicate account code " + code);
            }
            out.put(code, new Account(code, name, kind, normalSide(kind)));
        }
        return Collections.unmodifiableMap(out);
    }

    private static Object field(Map<?, ?> row, String key) {
        return row.containsKey(key) ? row.get(key) : UNKNOWN;
    }

    private static Line line(Object chart, Object value, int index, boolean located) {
        String where = "accounting.entry: line " + (index + 1);
        if (!(value instanceof Map<?, ?> row)) {
            throw refusal(where + " must be a record");
        }
        Object account = field(row, "account");
        if (account == UNKNOWN) {
            throw refusal(where + " has no account");
        }
        if (located) {
            Object found = GbOps.index(chart, account, new GbOps.Site("stdlib/accounting.bas", 87, 23));
            if (found == UNKNOWN) throw entryError(89, where + " names account "
                    + GbPrint.format(account) + ", which is not in the chart");
        }
        if (!(account instanceof String code) || !located && !((Map<?, ?>) chart).containsKey(code)) {
            throw refusal(where + " names account " + GbPrint.format(account) + ", which is not in the chart");
        }
        Object debit = field(row, "debit");
        Object credit = field(row, "credit");
        boolean hasDebit = debit != UNKNOWN;
        boolean hasCredit = credit != UNKNOWN;
        if (hasDebit && hasCredit) {
            throw refusal(where + " has both a debit and a credit");
        }
        if (!hasDebit && !hasCredit) {
            throw located ? entryError(98, where + " has neither a debit nor a credit")
                    : refusal(where + " has neither a debit nor a credit");
        }
        if (!((hasCredit ? credit : debit) instanceof Money amount)) {
            throw located ? entryError(105, where + " needs a money amount")
                    : refusal(where + " needs a money amount");
        }
        return new Line(code, hasCredit ? negate(amount) : amount,
                amount.currency().code(), hasDebit ? "debit" : "credit");
    }

    public static Entry entry(Map<String, Account> chart, Object when, Object memo, Object lines) {
        return entry(chart, when, memo, lines, false);
    }

    public static Entry entry(Object chart, Object when, Object memo, Object lines) {
        return entry(chart, when, memo, lines, true);
    }

    private static Entry entry(Object chart, Object when, Object memo, Object lines, boolean located) {
        if (!(when instanceof GbDateTime date)) {
            throw located ? entryError(126, "accounting.entry expects a date") : refusal("accounting.entry expects a date");
        }
        if (!(lines instanceof List<?> rows) || rows.size() < 2) {
            throw refusal("accounting.entry expects at least two lines");
        }
        List<Line> normalized = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            normalized.add(line(chart, rows.get(i), i, located));
        }
        Map<String, Money> totals = new LinkedHashMap<>();
        for (Line row : normalized) {
            accumulate(totals, row.currency(), row.amount());
        }
        for (Map.Entry<String, Money> total : totals.entrySet()) {
            if (total.getValue().units() != 0) {
                throw refusal("accounting.entry does not balance in " + total.getKey()
                        + ": debits minus credits is " + total.getValue());
            }
        }
        return new Entry(date, memo, normalized);
    }

    private static GbRuntimeException entryError(int line, String message) {
        return new GbRuntimeException(2000, message, "stdlib/accounting.bas", line, 13);
    }

    public static Ledger ledger() {
        return new Ledger(List.of(), null);
    }

    public static Ledger post(Object ledger, Object entry) {
        if (!(ledger instanceof Ledger lg)) {
            throw refusal("accounting.post expects a ledger from accounting.ledger()");
        }
        if (!(entry instanceof Entry e)) {
            throw refusal("accounting.post expects an entry from accounting.entry()");
        }
        if (lg.closedThrough() != null && !e.date().value().isAfter(lg.closedThrough().value())) {
            throw refusal("accounting.post: the period through " + lg.closedThrough()
                    + " is closed; an entry dated " + e.date() + " cannot be added");
        }
        return append(lg, e, lg.closedThrough());
    }

    private static Ledger append(Ledger lg, Entry e, GbDateTime seal) {
        List<Entry> entries = new ArrayList<>(lg.entries());
        entries.add(e);
        return new Ledger(entries, seal);
    }

    private static Money zero(Ledger lg) {
        if (lg.entries().isEmpty()) {
            throw refusal("accounting: an empty ledger has nothing to report");
        }
        return zero(lg.entries().get(0).lines().get(0).amount());
    }

    private static Money zero(Money m) {
        return new Money(m.currency(), 0);
    }

    private static Money negate(Money m) {
        return zero(m).subtract(m);
    }

    private static void accumulate(Map<String, Money> totals, String key, Money amount) {
        Money running = totals.get(key);
        totals.put(key, (running == null ? zero(amount) : running).add(amount));
    }

    public static Map<String, Money> balances(Ledger lg, GbDateTime upto) {
        Map<String, Money> out = new LinkedHashMap<>();
        for (Entry e : lg.entries()) {
            if (upto == null || !e.date().value().isAfter(upto.value())) {
                for (Line row : e.lines()) {
                    accumulate(out, row.account(), row.amount());
                }
            }
        }
        return Collections.unmodifiableMap(out);
    }

    public static TrialBalance trialBalance(Ledger lg) {
        Money zero = zero(lg);
        Map<String, Money> balances = balances(lg, null);
        List<TrialRow> rows = new ArrayList<>();
        Money debits = zero;
        Money credits = zero;
        for (String code : balances.keySet().stream().sorted().toList()) {
            Money amount = balances.get(code);
            Money debit = zero;
            Money credit = zero;
            int side = amount.compareTo(zero);
            if (side > 0) {
                debit = amount;
                debits = debits.add(amount);
            } else if (side < 0) {
                credit = negate(amount);
                credits = credits.add(credit);
            }
            rows.add(new TrialRow(code, debit, credit));
        }
        return new TrialBalance(List.copyOf(rows), debits, credits, debits.equals(credits));
    }

    private static Money kindTotal(Map<String, Account> chart, Map<String, Money> balances, String kind, Money zero) {
        Money total = zero;
        for (Map.Entry<String, Money> row : balances.entrySet()) {
            Account account = chart.get(row.getKey());
            if (account != null && account.kind().equals(kind)) {
                total = account.side().equals("debit") ? total.add(row.getValue()) : total.subtract(row.getValue());
            }
        }
        return total;
    }

    public static BalanceSheet balanceSheet(Map<String, Account> chart, Ledger lg, GbDateTime asOf) {
        Money zero = zero(lg);
        Map<String, Money> bal = balances(lg, asOf);
        Money assets = kindTotal(chart, bal, "asset", zero);
        Money liabilities = kindTotal(chart, bal, "liability", zero);
        Money equity = kindTotal(chart, bal, "equity", zero);
        Money revenue = kindTotal(chart, bal, "revenue", zero);
        Money expenses = kindTotal(chart, bal, "expense", zero);
        Money earnings = revenue.subtract(expenses);
        return new BalanceSheet(assets, liabilities, equity, earnings,
                assets.equals(liabilities.add(equity).add(earnings)));
    }

    public static IncomeStatement incomeStatement(Map<String, Account> chart, Ledger lg, GbDateTime start,
                                                  GbDateTime finish) {
        Money zero = zero(lg);
        List<Entry> kept = lg.entries().stream()
                .filter(e -> !e.date().value().isBefore(start.value()) && !e.date().value().isAfter(finish.value()))
                .toList();
        if (kept.isEmpty()) {
            return new IncomeStatement(zero, zero, zero);
        }
        Map<String, Money> bal = balances(new Ledger(kept, null), null);
        Money revenue = kindTotal(chart, bal, "revenue", zero);
        Money expenses = kindTotal(chart, bal, "expense", zero);
        return new IncomeStatement(revenue, expenses, revenue.subtract(expenses));
    }

    public static Ledger close(Map<String, Account> chart, Ledger lg, GbDateTime through, String equityAccount) {
        Money zero = zero(lg);
        Account equity = chart.get(equityAccount);
        if (equity == null) {
            throw refusal("accounting.close: " + equityAccount + " is not in the chart");
        }
        if (!equity.kind().equals("equity")) {
            throw refusal("accounting.close: " + equityAccount + " is of kind " + equity.kind() + ", not equity");
        }
        if (lg.closedThrough() != null && !through.value().isAfter(lg.closedThrough().value())) {
            throw refusal("accounting.close: the period through " + lg.closedThrough() + " is already closed");
        }
        Map<String, Money> balances = balances(lg, through);
        List<Map<String, Object>> lines = new ArrayList<>();
        Money net = zero;
        for (String code : balances.keySet().stream().sorted().toList()) {
            Account account = chart.get(code);
            if (account != null && (account.kind().equals("revenue") || account.kind().equals("expense"))) {
                Money amount = balances.get(code);
                if (!amount.equals(zero)) {
                    lines.add(amount.compareTo(zero) > 0
                            ? Map.of("account", code, "credit", amount)
                            : Map.of("account", code, "debit", negate(amount)));
                    net = net.subtract(amount);
                }
            }
        }
        if (lines.isEmpty()) {
            throw refusal("accounting.close: nothing to close in that period");
        }
        // stdlib/accounting.bas:338–342 emits an equity debit even for zero net.
        lines.add(net.compareTo(zero) > 0
                ? Map.of("account", equityAccount, "credit", net)
                : Map.of("account", equityAccount, "debit", negate(net)));
        return append(lg, entry(chart, through, "Closing entry", lines), through);
    }

    private static IllegalArgumentException refusal(String message) {
        return new IllegalArgumentException(message);
    }
}
