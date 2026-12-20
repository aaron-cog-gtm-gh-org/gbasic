package com.citi.cosmos.gbasic.money;

import com.citi.cosmos.gbasic.runtime.CurrencySpec;
import com.citi.cosmos.gbasic.runtime.GbMoney;
import com.citi.cosmos.gbasic.runtime.GbMoneyException;
import com.citi.cosmos.gbasic.runtime.MoneyRegistry;
import java.io.PrintStream;
import java.util.Objects;

/**
 * Migrated from {@code examples/money_cookbook/03_arithmetic_keeps_the_cents.bas}.
 *
 * <p>Demonstrates gBASIC's four guard digits below the minor unit, exact whole-number
 * multiplication above 2^53 scaled units, display formatting ({@code string()}) vs.
 * full-precision serialization ({@code money.text()}), and trapped 64-bit scaled-unit
 * overflow ({@code on error goto next}).
 */
public final class ArithmeticKeepsTheCentsProgram {

    /**
     * Executes the program with a fresh {@link MoneyRegistry} and returns exact LF-terminated stdout.
     */
    public String execute() {
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");
        StringBuilder out = new StringBuilder(384);

        // 03_arithmetic_keeps_the_cents.bas:8,11-12 (03-R01, 03-R02, 03-R04)
        GbMoney h = GbMoney.fromText(usd, "100.00");
        out.append("(100.00 / 3) * 3 = ")
                .append(h.divide(3L).multiply(3L).format())
                .append("   <- 99.99 without guard digits\n");
        out.append("(1.00 / 7) * 7   = ")
                .append(oneDollar(registry).divide(7L).multiply(7L).format())
                .append('\n');

        // 03_arithmetic_keeps_the_cents.bas:15-19 (03-R05)
        GbMoney cent = GbMoney.fromText(usd, "0.01");
        GbMoney third = cent.divide(3L);
        out.append('\n');
        out.append("0.01 / 3 displays as ").append(third.format()).append('\n');
        out.append("  but x3 gives back ").append(third.multiply(3L).format()).append('\n');

        // 03_arithmetic_keeps_the_cents.bas:22-24 (03-R06)
        GbMoney big = GbMoney.fromText(usd, "50000000000.01");
        out.append('\n');
        out.append("50000000000.01 x 3 = ").append(big.multiply(3L).format()).append('\n');

        // 03_arithmetic_keeps_the_cents.bas:30-34 (03-R07)
        third = oneDollar(registry).divide(3L);
        out.append('\n');
        out.append("a third of a dollar  = ")
                .append(third.format())
                .append("        <- on screen\n");
        out.append("  all of it          = ")
                .append(third.toFullText())
                .append("  <- in a file\n");
        out.append("  times three        = ").append(third.multiply(3L).format()).append('\n');

        // 03_arithmetic_keeps_the_cents.bas:38-46 (03-R08, 03-R09, 03-R10a, 03-R10b, 03-R11)
        try {
            GbMoney ceiling = GbMoney.fromText(usd, "9223372036854.77");
            ceiling.add(cent);
        } catch (GbMoneyException ex) {
            out.append('\n');
            out.append("past the ceiling: ").append(ex.getMessage()).append('\n');
        }

        return out.toString();
    }

    /**
     * Writes exact program stdout to {@code out}.
     */
    public void run(PrintStream out) {
        Objects.requireNonNull(out, "out").print(execute());
    }

    /**
     * Port of {@code function one_dollar()} ({@code 03_arithmetic_keeps_the_cents.bas:49-52},
     * rule {@code 03-R03}).
     */
    public GbMoney oneDollar(MoneyRegistry registry) {
        CurrencySpec usd = Objects.requireNonNull(registry, "registry").get("USD");
        return GbMoney.fromText(usd, "1.00");
    }

    public static void main(String[] args) {
        new ArithmeticKeepsTheCentsProgram().run(System.out);
    }
}
