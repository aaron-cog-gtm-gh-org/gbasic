package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.number;

public final class StatsPowerTest {
    private StatsPowerTest() {}

    public static void main(String[] args) {
        var alpha = number("0.05");
        rounded("nct 2,10,1.5", Stats.nctCdf(num(2), num(10), number("1.5")));
        rounded("nct 0.5,20,2", Stats.nctCdf(number("0.5"), num(20), num(2)));
        rounded("nct -1,15,0.5", Stats.nctCdf(num(-1), num(15), number("0.5")));

        rounded("ncf 2,3,20,5", Stats.ncfCdf(num(2), num(3), num(20), num(5)));
        rounded("ncf 4,4,12,10", Stats.ncfCdf(num(4), num(4), num(12), num(10)));

        rounded("pow_ind 0.5,30,2", Stats.powerTtest(number("0.5"), num(30), alpha, num(2)));
        rounded("pow_ind 0.8,20,2", Stats.powerTtest(number("0.8"), num(20), alpha, num(2)));
        rounded("pow_ind 0.5,30,1", Stats.powerTtest(number("0.5"), num(30), alpha, num(1)));

        rounded("pow_paired 0.5,30,2", Stats.powerTtestPaired(number("0.5"), num(30), alpha, num(2)));
        rounded("pow_paired 0.8,15,2", Stats.powerTtestPaired(number("0.8"), num(15), alpha, num(2)));

        rounded("pow_anova 3,20,0.25", Stats.powerAnova(num(3), num(20), number("0.25"), alpha));
        rounded("pow_anova 4,15,0.4", Stats.powerAnova(num(4), num(15), number("0.4"), alpha));

        print("n 0.5,0.8,2 " + format(Stats.sampleSizeTtest(number("0.5"), number("0.8"), alpha, num(2))));
        print("n 0.8,0.9,2 " + format(Stats.sampleSizeTtest(number("0.8"), number("0.9"), alpha, num(2))));
        print("n 0.3,0.8,1 " + format(Stats.sampleSizeTtest(number("0.3"), number("0.8"), alpha, num(1))));

        print("guard_nct " + format(Stats.nctCdf(num(1), num(0), num(1))));
        print("guard_anova " + format(Stats.powerAnova(num(1), num(20), number("0.25"), alpha)));
        print("guard_n " + format(Stats.sampleSizeTtest(num(0), number("0.8"), alpha, num(2))));
    }

    private static void rounded(String label, Object value) {
        print(label + " " + format(((GbNumber) value).round(6)));
    }
}
