package org.gbasic.migration.examples.money_cookbook;

import java.util.List;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;

import static org.gbasic.migration.runtime.GbNumber.inexact;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class Example08IsItWorthIt {
    private Example08IsItWorthIt() {}

    public static void main(String[] args) {
        var outlay = Money.of("USD", "50000.00");
        var saving = Money.of("USD", "15000.00");
        var flows = List.of(saving, saving, saving, saving, saving);

        var worth = Finance.npv(parse("0.10"), flows);
        print("savings are worth today: " + format(worth));
        print("the machine costs:       " + format(outlay));
        print("net:                     " + format(worth.subtract(outlay)));

        print("");
        var spent = Money.of("USD", "-50000.00");
        print("internal rate of return: " + percent(List.of(spent, saving, saving, saving, saving, saving), 2));

        print("");
        print("at 5%:  " + format(Finance.npv(parse("0.05"), flows)));
        print("at 20%: " + format(Finance.npv(parse("0.20"), flows)));

        print("");
        var penny = Money.of("USD", "1.00");
        print("one dollar back on 50,000: " + percent(List.of(spent, penny), 3));

        print("");
        try {
            Finance.irr(List.of(saving, saving));
        } catch (GbError error) {
            print("all-positive flows: " + error.getMessage());
        }
    }

    private static String percent(List<Money> flows, int places) {
        var rate = Finance.irr(flows);
        return format(inexact(rate.doubleValue() * 100).round(places)) + "%";
    }
}
