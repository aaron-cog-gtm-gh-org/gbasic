package org.gbasic.migration.examples.money_cookbook;

import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example09Depreciation {
    private Example09Depreciation() {}

    public static void main(String[] args) {
        var cost = Money.of("USD", "50000.00");
        var salvage = Money.of("USD", "5000.00");
        var life = integer(10);

        print("a 50,000 asset, 5,000 salvage, 10 years");
        print("");
        print("straight line, every year: " + format(Finance.sln(cost, salvage, life)));

        print("");
        print("year   sum-of-years  declining-balance");
        for (long year = 1; year <= 5; year++) {
            print(pad(format(year), 7) + pad(format(Finance.syd(cost, salvage, life, integer(year))), 14)
                    + format(Finance.ddb(cost, salvage, life, integer(year))));
        }

        var total = Money.of("USD", "0.00");
        for (long year = 1; year <= life.exactValue().longValueExact(); year++) {
            total = total.add(Finance.syd(cost, salvage, life, integer(year)));
        }
        print("");
        print("sum-of-years total:  " + format(total));
        print("cost minus salvage:  " + format(cost.subtract(salvage)));

        print("");
        print("declining balance, year 10: " + format(Finance.ddb(cost, salvage, life, integer(10))));
    }

    static String pad(String text, int width) {
        int length = text.codePointCount(0, text.length());
        return length < width ? text + " ".repeat(width - length) : text;
    }
}
