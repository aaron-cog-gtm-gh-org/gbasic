package org.gbasic.migration.examples.money_cookbook;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

public final class Example03ArithmeticKeepsTheCents {
    private Example03ArithmeticKeepsTheCents() {}

    public static void main(String[] args) {
        GbNumber three = GbNumber.integer(3);
        GbNumber seven = GbNumber.integer(7);
        Money hundred = Money.of("USD", "100.00");

        GbPrint.print("(100.00 / 3) * 3 = " + hundred.divide(three).multiply(three) + "   <- 99.99 without guard digits");
        GbPrint.print("(1.00 / 7) * 7   = " + oneDollar().divide(seven).multiply(seven));

        Money cent = Money.of("USD", "0.01");
        Money third = cent.divide(three);
        GbPrint.print("");
        GbPrint.print("0.01 / 3 displays as " + third);
        GbPrint.print("  but x3 gives back " + third.multiply(three));

        Money big = Money.of("USD", "50000000000.01");
        GbPrint.print("");
        GbPrint.print("50000000000.01 x 3 = " + big.multiply(three));

        third = oneDollar().divide(three);
        GbPrint.print("");
        GbPrint.print("a third of a dollar  = " + third + "        <- on screen");
        GbPrint.print("  all of it          = " + third.text() + "  <- in a file");
        GbPrint.print("  times three        = " + third.multiply(three));

        try {
            Money ceiling = Money.of("USD", "9223372036854.77");
            ceiling.add(cent);
        } catch (ArithmeticException error) {
            GbPrint.print("");
            GbPrint.print("past the ceiling: " + error.getMessage());
        }
    }

    private static Money oneDollar() {
        return Money.of("USD", "1.00");
    }
}
