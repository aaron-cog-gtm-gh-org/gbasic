package org.gbasic.migration.examples;

import java.util.List;
import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.inexact;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsResampleTest {
    private static final String SOURCE = "examples/stats_resample_test.bas";
    private static final GbFunction AVG = new GbFunction(new GbFunction.Name("avg", null), 1,
            call -> mean((List<?>) call.argument(0)));

    private StatsResampleTest() {}

    public static void main(String[] args) {
        Stats.seedRandom(num(42));
        print("r1 " + format(Stats.random().round(6)));
        print("r2 " + format(Stats.random().round(6)));
        for (int i = 1; i <= 3; i++) {
            print("i" + i + " " + format(Stats.randomInt(num(1), num(6), SOURCE, 15 + i, 5)));
        }

        Stats.seedRandom(num(42));
        print("r1again " + format(Stats.random().round(6)));

        Stats.seedRandom(num(2024));
        var data = List.of(num(10), num(20), num(30), num(40), num(50));
        var shuffled = (List<?>) Stats.shuffle(data);
        print("shuffle " + format(shuffled));
        print("orig_intact " + format(data));
        var total = num(0);
        for (Object item : shuffled) {
            total = total.calculate(ADD, (GbNumber) item, code -> System.err.printf(
                    "warning: this sum of exact integers does not fit a whole number the runtime can hold, "
                            + "so the answer is approximate from here on at %s:31:35 [%d]%n", SOURCE, code));
        }
        print("shuffle_sum " + format(total));

        print("sample3 " + format(Stats.sample(data, num(3))));
        print("sample0 " + format(Stats.sample(data, num(0))));
        print("sample_over " + format(Stats.sample(data, num(9))));

        var resample = (List<?>) Stats.resample(data, num(8));
        print("resample8 " + format(resample));
        print("resample_len " + format(num(resample.size())));

        Stats.seedRandom(num(99));
        var bootstrap = (List<?>) Stats.bootstrap(data, AVG, num(3000));
        print("boot_n " + format(num(bootstrap.size())));
        print("boot_mean " + format(mean(bootstrap).round(3)));
        print("boot_se " + format(sampleDeviation(bootstrap).round(3)));
        print("boot_empty " + format(Stats.bootstrap(List.of(), AVG, num(10))));
    }

    private static GbNumber mean(List<?> values) {
        double total = 0;
        for (Object value : values) {
            total += ((GbNumber) value).doubleValue();
        }
        return inexact(total / values.size());
    }

    private static GbNumber sampleDeviation(List<?> values) {
        double mean = mean(values).doubleValue();
        double squared = 0;
        for (Object value : values) {
            double delta = ((GbNumber) value).doubleValue() - mean;
            squared += delta * delta;
        }
        return inexact(Math.sqrt(squared / (values.size() - 1)));
    }
}
