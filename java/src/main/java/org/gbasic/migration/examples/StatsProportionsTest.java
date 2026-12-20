package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.number;
import static org.gbasic.migration.runtime.GbValues.record;

public final class StatsProportionsTest {
    private StatsProportionsTest() {}

    public static void main(String[] args) {
        var one = (Map<?, ?>) Stats.propTest1(num(30), num(200), number("0.1"));
        print("prop1 z " + rounded(one.get("z")) + " p " + rounded(one.get("p_value"))
                + " ci " + rounded(one.get("ci_low")) + " " + rounded(one.get("ci_high")));

        var two = (Map<?, ?>) Stats.propTest2(num(45), num(100), num(30), num(100));
        print("prop2 z " + rounded(two.get("z")) + " p " + rounded(two.get("p_value"))
                + " diff " + rounded(two.get("diff")) + " ci " + rounded(two.get("ci_low"))
                + " " + rounded(two.get("ci_high")));

        var ab = (Map<?, ?>) Stats.abTest(record("successes", num(120), "n", num(1000)),
                record("successes", num(150), "n", num(1000)));
        print("ab lift " + rounded(ab.get("lift")) + " diff " + rounded(ab.get("diff"))
                + " p " + rounded(ab.get("p_value")) + " sig " + format(ab.get("significant")));

        for (Object result : (List<?>) Stats.funnel(List.of(num(1000), num(600), num(350), num(200)))) {
            var row = (Map<?, ?>) result;
            print("funnel " + format(row.get("stage")) + " count " + format(row.get("count"))
                    + " conv " + rounded(row.get("conversion")) + " cum " + rounded(row.get("cumulative"))
                    + " drop " + rounded(row.get("dropoff")));
        }

        var transactions = List.of(transaction(1, 1, 50), transaction(1, 5, 30), transaction(1, 9, 20),
                transaction(2, 2, 200), transaction(3, 8, 40), transaction(3, 10, 60),
                transaction(4, 3, 500), transaction(4, 7, 100), transaction(4, 10, 100));
        for (Object result : (List<?>) Stats.rfm(transactions)) {
            var row = (Map<?, ?>) result;
            print("rfm c" + format(row.get("customer")) + " r " + format(row.get("recency"))
                    + " f " + format(row.get("frequency")) + " m " + format(row.get("monetary"))
                    + " score " + format(row.get("rfm")));
        }

        var events = List.of(event(1, 0, 0), event(2, 0, 0), event(3, 0, 0),
                event(1, 0, 1), event(2, 0, 1), event(1, 0, 2),
                event(4, 1, 0), event(5, 1, 0), event(4, 1, 1));
        for (Object result : (List<?>) Stats.cohortRetention(events)) {
            var row = (Map<?, ?>) result;
            var line = new StringBuilder("cohort ").append(format(row.get("cohort")))
                    .append(" size ").append(format(row.get("size"))).append(" ret");
            for (Object rate : (List<?>) row.get("retention")) {
                line.append(' ').append(rounded(rate));
            }
            print(line.toString());
        }

        print("guard_prop1 " + format(Stats.propTest1(num(5), num(0), number("0.5"))));
        print("guard_funnel " + format(Stats.funnel(List.of())));
        print("guard_rfm " + format(Stats.rfm(List.of())));
    }

    private static Map<String, Object> transaction(long customer, long day, long amount) {
        return record("customer", num(customer), "day", num(day), "amount", num(amount));
    }

    private static Map<String, Object> event(long customer, long cohort, long period) {
        return record("customer", num(customer), "cohort", num(cohort), "period", num(period));
    }

    private static String rounded(Object value) {
        return format(((GbNumber) value).round(6));
    }
}
