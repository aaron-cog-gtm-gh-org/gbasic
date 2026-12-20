package org.gbasic.migration.examples.money_cookbook;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

public final class Example01ExactByConstruction {
    private static final Money.Unit USD = Money.Unit.iso("USD");

    private Example01ExactByConstruction() {}

    public static void main(String[] args) {
        Money price = Money.of(USD, "19.95");
        GbPrint.print("from text    : " + price);
        Money same = Money.of(USD, GbNumber.parse("19.95"));
        GbPrint.print("from a literal: " + same);
        GbPrint.print("identical     : " + price.equals(same));

        Money total = addCents(1000);
        GbPrint.print("");
        GbPrint.print("0.01 added 1000 times = " + total);

        GbNumber approx = GbNumber.parse("0.0");
        GbNumber step = GbNumber.parse("0.01");
        for (int i = 0; i < 1000; i++) {
            approx = approx.calculate(GbNumber.Operator.ADD, step, System.err::println);
        }
        GbPrint.print("the same in numbers   = " + approx + "   <- not 10");

        GbPrint.print("");
        Money fuel = Money.of(USD, "3.459");
        GbPrint.print("posted 3.459/gal     = " + fuel + "   <- display rounds");
        GbPrint.print("  ten gallons        = " + fuel.multiply(GbNumber.integer(10)) + "  <- the value did not");

        GbPrint.print("");
        try {
            Money.of(USD, "1.23456789");
        } catch (ArithmeticException error) {
            GbPrint.print("authored 1.23456789 : " + error.getMessage());
        }

        GbNumber product = GbNumber.parse("19.95")
                .calculate(GbNumber.Operator.MULTIPLY, GbNumber.parse("1.08"), System.err::println);
        GbPrint.print("computed 19.95*1.08 : " + Money.of(USD, product));
    }

    static Money addCents(int count) {
        Money total = Money.of(USD, "0.00");
        Money cent = Money.of(USD, "0.01");
        for (int i = 0; i < count; i++) {
            total = total.add(cent);
        }
        return total;
    }
}
