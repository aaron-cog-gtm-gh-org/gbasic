package org.gbasic.migration.examples;

import java.io.PrintStream;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

/** Converted from examples/money_test.bas. */
public final class MoneyTest {
    private MoneyTest() {}

    public static void main(String[] args) {
        Money price = Money.of(Money.Unit.iso("USD"), GbNumber.parse("19.95"));
        run(price, GbNumber.parse("0.08"), System.out);
    }

    static void run(Money price, GbNumber taxRate, PrintStream out) {
        Money tax = price.multiply(taxRate);
        Money total = price.add(tax);

        GbPrint.print(out, price);
        GbPrint.print(out, tax);
        GbPrint.print(out, total);

        if (total.compareTo(price) > 0) {
            GbPrint.print(out, "greater");
        }
    }
}
