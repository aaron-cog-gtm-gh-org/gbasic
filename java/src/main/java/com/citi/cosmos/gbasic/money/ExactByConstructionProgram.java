package com.citi.cosmos.gbasic.money;

import com.citi.cosmos.gbasic.runtime.CurrencySpec;
import com.citi.cosmos.gbasic.runtime.GbFormat;
import com.citi.cosmos.gbasic.runtime.GbMoney;
import com.citi.cosmos.gbasic.runtime.GbMoneyException;
import com.citi.cosmos.gbasic.runtime.MoneyRegistry;
import java.io.PrintStream;
import java.math.BigDecimal;

/**
 * Java 17 migration of {@code examples/money_cookbook/01_exact_by_construction.bas}.
 *
 * <p>Spec: {@code docs/specs/01_exact_by_construction.md} (Rules R01-R12).
 */
public final class ExactByConstructionProgram {

    public String execute() {
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");
        StringBuilder out = new StringBuilder();

        // R01 (examples/money_cookbook/01_exact_by_construction.bas:9-10)
        GbMoney price = GbMoney.fromText(usd, "19.95");
        out.append("from text    : ").append(price.format()).append('\n');

        // R02 (examples/money_cookbook/01_exact_by_construction.bas:14-15)
        GbMoney same = GbMoney.fromLiteral(usd, new BigDecimal("19.95"));
        out.append("from a literal: ").append(same.format()).append('\n');

        // R03 (examples/money_cookbook/01_exact_by_construction.bas:16)
        out.append("identical     : ").append(GbFormat.formatBool(price.sameValue(same))).append('\n');

        // R04-R05 (examples/money_cookbook/01_exact_by_construction.bas:19-27)
        GbMoney total = accumulateExactCents(usd, 1000);
        out.append('\n');
        out.append("0.01 added 1000 times = ").append(total.format()).append('\n');

        // R06 (examples/money_cookbook/01_exact_by_construction.bas:29-35)
        // Intentional IEEE-754 binary64 double drift demonstration matching Basic lines 29-35.
        double approx = accumulateDoubleDrift(1000);
        out.append("the same in numbers   = ")
                .append(GbFormat.formatDouble(approx))
                .append("   <- not 10\n");

        // R07-R08 (examples/money_cookbook/01_exact_by_construction.bas:41-44)
        out.append('\n');
        GbMoney fuel = GbMoney.fromText(usd, "3.459");
        out.append("posted 3.459/gal     = ")
                .append(fuel.format())
                .append("   <- display rounds\n");
        out.append("  ten gallons        = ")
                .append(fuel.multiply(10).format())
                .append("  <- the value did not\n");

        // R09-R11 (examples/money_cookbook/01_exact_by_construction.bas:50-57)
        // Maps gBASIC `on error goto next` / `if error` / `error.clear()` / `on error stop`.
        out.append('\n');
        String trappedError = tryAuthoredText(usd, "1.23456789");
        if (trappedError != null) {
            out.append("authored 1.23456789 : ").append(trappedError).append('\n');
        }

        // R12 (examples/money_cookbook/01_exact_by_construction.bas:58-59)
        GbMoney computed = computeFromProduct(usd, new BigDecimal("19.95"), new BigDecimal("1.08"));
        out.append("computed 19.95*1.08 : ").append(computed.format()).append('\n');

        return out.toString();
    }

    public void run(PrintStream out) {
        out.print(execute());
    }

    public static void main(String[] args) {
        new ExactByConstructionProgram().run(System.out);
    }

    static GbMoney accumulateExactCents(CurrencySpec currency, int iterations) {
        GbMoney total = GbMoney.fromText(currency, "0.00");
        GbMoney cent = GbMoney.fromText(currency, "0.01");
        for (int i = 0; i < iterations; i++) {
            total = total.add(cent);
        }
        return total;
    }

    /**
     * Intentional binary64 drift loop from {@code examples/money_cookbook/01_exact_by_construction.bas:29-34}.
     */
    static double accumulateDoubleDrift(int iterations) {
        double approx = 0.0;
        for (int i = 0; i < iterations; i++) {
            approx = approx + 0.01;
        }
        return approx;
    }

    /**
     * Guards {@code bad {USD}= text} under {@code on error goto next}
     * ({@code examples/money_cookbook/01_exact_by_construction.bas:51-57}).
     * Returns the trapped {@code error.message}, or {@code null} if parsing succeeded.
     */
    static String tryAuthoredText(CurrencySpec currency, String text) {
        try {
            GbMoney.fromText(currency, text);
            return null;
        } catch (GbMoneyException ex) {
            return ex.getMessage();
        }
    }

    static GbMoney computeFromProduct(CurrencySpec currency, BigDecimal left, BigDecimal right) {
        return GbMoney.fromComputed(currency, left.multiply(right));
    }
}
