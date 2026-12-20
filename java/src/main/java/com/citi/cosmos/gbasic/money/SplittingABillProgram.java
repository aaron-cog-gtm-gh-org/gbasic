package com.citi.cosmos.gbasic.money;

import com.citi.cosmos.gbasic.runtime.CurrencySpec;
import com.citi.cosmos.gbasic.runtime.GbFormat;
import com.citi.cosmos.gbasic.runtime.GbMoney;
import com.citi.cosmos.gbasic.runtime.MoneyAllocator;
import com.citi.cosmos.gbasic.runtime.MoneyRegistry;
import java.io.PrintStream;
import java.util.List;
import java.util.Objects;

/**
 * Migrated from {@code examples/money_cookbook/04_splitting_a_bill.bas}
 * (spec: {@code docs/specs/04_splitting_a_bill.md}).
 */
public final class SplittingABillProgram {

    /**
     * Executes {@code 04_splitting_a_bill.bas} with a fresh {@link MoneyRegistry}
     * and returns the exact LF-terminated stdout produced by gBASIC.
     */
    public String execute() {
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");
        CurrencySpec jpy = registry.get("JPY");
        StringBuilder out = new StringBuilder(256);

        // R01 (04_splitting_a_bill.bas:8-9): bill {USD}= "100.00"
        GbMoney bill = GbMoney.fromText(usd, "100.00");

        // R02 (04_splitting_a_bill.bas:11-12): parts = money.allocate(bill, 3)
        List<GbMoney> parts = MoneyAllocator.allocate(bill, 3);
        out.append("100.00 three ways: ").append(GbFormat.formatMoneyList(parts)).append('\n');

        // R03 (04_splitting_a_bill.bas:17-21): sum conservation loop over parts
        GbMoney total = GbMoney.fromText(usd, "0.00");
        for (GbMoney p : parts) {
            total = total.add(p);
        }
        out.append("  they sum to:     ").append(total.format()).append('\n');

        // R04 (04_splitting_a_bill.bas:24): blank separator line
        out.append('\n');

        // R05 (04_splitting_a_bill.bas:25-26): shares = money.allocate(bill, [1, 1, 2])
        List<GbMoney> shares = MoneyAllocator.allocate(bill, new long[] {1L, 1L, 2L});
        out.append("split 1:1:2      : ").append(GbFormat.formatMoneyList(shares)).append('\n');

        // R06 (04_splitting_a_bill.bas:27-28): awkward = money.allocate(bill, [1, 1, 1, 1, 1, 1, 7])
        // Remainder cents are distributed left-to-right by index among nonzero weights (src/eval.c:40045-40049).
        List<GbMoney> awkward = MoneyAllocator.allocate(bill, new long[] {1L, 1L, 1L, 1L, 1L, 1L, 7L});
        out.append("split six and one: ").append(GbFormat.formatMoneyList(awkward)).append('\n');

        // R07 (04_splitting_a_bill.bas:29-33): sum conservation loop + exact equality t2 = bill
        GbMoney t2 = GbMoney.fromText(usd, "0.00");
        for (GbMoney p : awkward) {
            t2 = t2.add(p);
        }
        out.append("  still exact:     ").append(GbFormat.formatBool(t2.sameValue(bill))).append('\n');

        // R08 (04_splitting_a_bill.bas:36): blank separator line
        out.append('\n');

        // R09 (04_splitting_a_bill.bas:37-39): y {JPY}= "100"; money.allocate(y, 3)
        GbMoney y = GbMoney.fromText(jpy, "100");
        List<GbMoney> yenParts = MoneyAllocator.allocate(y, 3);
        out.append("JPY 100 three ways: ").append(GbFormat.formatMoneyList(yenParts)).append('\n');

        return out.toString();
    }

    /**
     * Writes the exact output of {@link #execute()} to {@code out}.
     */
    public void run(PrintStream out) {
        Objects.requireNonNull(out, "out");
        out.print(execute());
    }

    public static void main(String[] args) {
        new SplittingABillProgram().run(System.out);
    }
}
