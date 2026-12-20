package org.gbasic.migration.examples.money_cookbook;

import java.time.LocalDate;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.MoneyExchange;

/** Converted from examples/money_cookbook/05_converting_currency.bas. */
public final class Example05ConvertingCurrency {
    private Example05ConvertingCurrency() {}

    public static void main(String[] args) {
        GbDateTime jan = GbDateTime.date(LocalDate.of(2026, 1, 1), GbDateTime.Precision.DAY);
        GbDateTime jun = GbDateTime.date(LocalDate.of(2026, 6, 1), GbDateTime.Precision.DAY);
        GbDateTime mar = GbDateTime.date(LocalDate.of(2026, 3, 1), GbDateTime.Precision.DAY);
        GbDateTime dec = GbDateTime.date(LocalDate.of(2026, 12, 1), GbDateTime.Precision.DAY);

        MoneyExchange fx = new MoneyExchange();
        fx.rate("USD", "EUR", "0.92", jan);
        fx.rate("USD", "EUR", "0.95", jun);
        fx.rate("USD", "JPY", "151.25", jan);

        Money u = Money.of("USD", "1000.00");

        GbPrint.print("on 2026-03-01: " + GbPrint.format(fx.convert(u, "EUR", mar)));
        GbPrint.print("on 2026-12-01: " + GbPrint.format(fx.convert(u, "EUR", dec))
                + "   (June's rate, still current)");

        GbPrint.print("in yen:        " + GbPrint.format(fx.convert(u, "JPY", jan)));

        GbPrint.print("");
        MoneyExchange.Quote r = fx.rateOn("USD", "EUR", mar);
        GbPrint.print("March used rate " + r.rate() + " dated " + GbPrint.format(r.asOf()));

        GbPrint.print("");
        Money e = Money.of("EUR", "500.00");
        try {
            fx.convert(e, "USD", jun);
        } catch (IllegalStateException error) {
            GbPrint.print("the other way: " + error.getMessage());
        }

        GbPrint.print("");
        GbPrint.print("USD to USD:    " + GbPrint.format(fx.convert(u, "USD", jun)));
    }
}
