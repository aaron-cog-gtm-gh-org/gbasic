package org.gbasic.migration.examples.money_cookbook;

import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example07Amortization {
    private Example07Amortization() {}

    public static void main(String[] args) {
        var loan = Money.of("USD", "10000.00");
        var rows = Finance.schedule(parse("0.005"), integer(12), loan);

        print("period   payment  interest principal   balance");
        for (var row : rows) {
            print(pad(format(row.period()), 6) + pad(format(row.payment()), 10) + pad(format(row.interest()), 9)
                    + pad(format(row.principal()), 10) + pad(format(row.balance()), 10));
        }

        var zero = Money.of("USD", "0.00");
        var last = rows.get(rows.size() - 1);
        print("");
        print("final balance is zero:            " + last.balance().equals(zero));

        var paid = zero;
        var interest = zero;
        for (var row : rows) {
            paid = paid.add(row.principal());
            interest = interest.add(row.interest());
        }
        print("principal parts sum to the loan:  " + paid.equals(loan));
        print("total interest paid:              " + format(interest));
    }

    static String pad(String text, int width) {
        int length = text.codePointCount(0, text.length());
        return length < width ? text + " ".repeat(width - length) : text;
    }
}
