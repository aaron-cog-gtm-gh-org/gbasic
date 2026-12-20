package com.citi.cosmos.gbasic.money;

import com.citi.cosmos.gbasic.runtime.FxRateTable;
import com.citi.cosmos.gbasic.runtime.GbFormat;
import com.citi.cosmos.gbasic.runtime.GbMoney;
import com.citi.cosmos.gbasic.runtime.GbMoneyException;
import com.citi.cosmos.gbasic.runtime.MoneyRegistry;
import java.io.PrintStream;
import java.time.LocalDate;

/**
 * Java 17 migration of {@code examples/money_cookbook/05_converting_currency.bas}.
 *
 * <p>Behavioral specification: {@code docs/specs/05_converting_currency.md} (Rules 05CC-R01..R15).
 */
public final class ConvertingCurrencyProgram {

    public String execute() {
        MoneyRegistry registry = new MoneyRegistry();
        FxRateTable fx = new FxRateTable(registry);
        StringBuilder out = new StringBuilder(320);

        // 05_converting_currency.bas:8-11 (05CC-R02)
        LocalDate jan = LocalDate.parse("2026-01-01");
        LocalDate jun = LocalDate.parse("2026-06-01");
        LocalDate mar = LocalDate.parse("2026-03-01");
        LocalDate dec = LocalDate.parse("2026-12-01");

        // 05_converting_currency.bas:15-17 (05CC-R03..R05)
        fx.registerRate("USD", "EUR", "0.92", jan);
        fx.registerRate("USD", "EUR", "0.95", jun);
        fx.registerRate("USD", "JPY", "151.25", jan);

        // 05_converting_currency.bas:19 (05CC-R06)
        GbMoney u = GbMoney.fromText(registry.get("USD"), "1000.00");

        // 05_converting_currency.bas:23-24 (05CC-R07..R08)
        out.append("on 2026-03-01: ").append(fx.convert(u, "EUR", mar).format()).append('\n');
        out.append("on 2026-12-01: ")
                .append(fx.convert(u, "EUR", dec).format())
                .append("   (June's rate, still current)")
                .append('\n');

        // 05_converting_currency.bas:27 (05CC-R09)
        out.append("in yen:        ").append(fx.convert(u, "JPY", jan).format()).append('\n');

        // 05_converting_currency.bas:30-32 (05CC-R10..R11)
        out.append('\n');
        FxRateTable.RateEntry r = fx.rateOn("USD", "EUR", mar);
        out.append("March used rate ")
                .append(r.rateText())
                .append(" dated ")
                .append(GbFormat.formatDate(r.asOf()))
                .append('\n');

        // 05_converting_currency.bas:36-44 (05CC-R12..R14): on error goto next .. on error stop
        out.append('\n');
        GbMoney e = GbMoney.fromText(registry.get("EUR"), "500.00");
        try {
            fx.convert(e, "USD", jun);
        } catch (GbMoneyException ex) {
            out.append("the other way: ").append(ex.getMessage()).append('\n');
        }

        // 05_converting_currency.bas:48-49 (05CC-R15): same-currency identity passthrough
        out.append('\n');
        out.append("USD to USD:    ").append(fx.convert(u, "USD", jun).format()).append('\n');

        return out.toString();
    }

    public void run(PrintStream out) {
        out.print(execute());
    }

    public static void main(String[] args) {
        new ConvertingCurrencyProgram().run(System.out);
    }
}
