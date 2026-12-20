package org.gbasic.migration.examples.money_cookbook;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.MoneyCurrencies;

public final class Example02Currencies {
    private Example02Currencies() {}

    public static void main(String[] args) {
        MoneyCurrencies currencies = new MoneyCurrencies();
        Money usd = Money.of(currencies.unit("USD"), "19.95");
        Money eur = Money.of(currencies.unit("EUR"), "19.95");
        Money jpy = Money.of(currencies.unit("JPY"), "1995");
        Money kwd = Money.of(currencies.unit("KWD"), "19.950");

        GbPrint.print("USD " + usd);
        GbPrint.print("EUR " + eur);
        GbPrint.print("JPY " + jpy + "     <- no decimal places");
        GbPrint.print("KWD " + kwd + "  <- three");

        GbPrint.print("");
        try {
            usd.add(eur);
        } catch (IllegalArgumentException error) {
            GbPrint.print("USD + EUR : " + error.getMessage());
        }
        try {
            usd.compareTo(eur);
        } catch (IllegalArgumentException error) {
            GbPrint.print("USD < EUR : " + error.getMessage());
        }
        GbPrint.print("USD = EUR : " + usd.equals(eur));

        GbPrint.print("");
        currencies.register("ITL", 0);
        Money lira = Money.of(currencies.unit("ITL"), "1000");
        GbPrint.print("registered ITL: " + lira);
        GbPrint.print("currencies known: " + currencies.count());
    }
}
