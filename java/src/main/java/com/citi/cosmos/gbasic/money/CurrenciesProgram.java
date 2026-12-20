package com.citi.cosmos.gbasic.money;

import com.citi.cosmos.gbasic.runtime.GbFormat;
import com.citi.cosmos.gbasic.runtime.GbMoney;
import com.citi.cosmos.gbasic.runtime.GbMoneyException;
import com.citi.cosmos.gbasic.runtime.MoneyRegistry;
import java.io.PrintStream;
import java.util.Objects;

/**
 * Java 17 migration of {@code examples/money_cookbook/02_currencies.bas}.
 *
 * <p>Spec: {@code docs/specs/02_currencies.md}.
 */
public final class CurrenciesProgram {

    public String execute() {
        MoneyRegistry registry = new MoneyRegistry();
        StringBuilder out = new StringBuilder(300);

        // 02_currencies.bas:8-11 — ISO 4217 currency modifiers with distinct minor-unit exponents
        GbMoney u = GbMoney.fromText(registry.get("USD"), "19.95");
        GbMoney e = GbMoney.fromText(registry.get("EUR"), "19.95");
        GbMoney j = GbMoney.fromText(registry.get("JPY"), "1995");
        GbMoney k = GbMoney.fromText(registry.get("KWD"), "19.950");

        // 02_currencies.bas:13-16 — exact minor-unit formatting and column alignment spaces
        out.append("USD ").append(u.format()).append('\n');
        out.append("EUR ").append(e.format()).append('\n');
        out.append("JPY ").append(j.format()).append("     <- no decimal places\n");
        out.append("KWD ").append(k.format()).append("  <- three\n");

        // 02_currencies.bas:19-31 — on error goto next traps cross-currency + and <
        out.append('\n');
        try {
            u.add(e);
        } catch (GbMoneyException ex) {
            out.append("USD + EUR : ").append(ex.getMessage()).append('\n');
        }
        try {
            u.compareTo(e);
        } catch (GbMoneyException ex) {
            out.append("USD < EUR : ").append(ex.getMessage()).append('\n');
        }

        // 02_currencies.bas:36 — on error stop active; equality returns false without raising
        out.append("USD = EUR : ").append(GbFormat.formatBool(u.sameValue(e))).append('\n');

        // 02_currencies.bas:40-44 — register withdrawn currency ITL (exponent 0); count = 179
        out.append('\n');
        registry.register("ITL", 0);
        GbMoney lira = GbMoney.fromText(registry.get("ITL"), "1000");
        out.append("registered ITL: ").append(lira.format()).append('\n');
        out.append("currencies known: ").append(registry.currencies().size()).append('\n');

        return out.toString();
    }

    public void run(PrintStream out) {
        Objects.requireNonNull(out, "out");
        out.print(execute());
    }

    public static void main(String[] args) {
        new CurrenciesProgram().run(System.out);
    }
}
