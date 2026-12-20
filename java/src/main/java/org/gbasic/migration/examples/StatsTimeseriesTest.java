package org.gbasic.migration.examples;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.number;

public final class StatsTimeseriesTest {
    private StatsTimeseriesTest() {}

    public static void main(String[] args) {
        var series = integers(3, 1, 4, 1, 5, 9, 2, 6, 5, 3, 5, 8, 9, 7, 9);
        var sm = (List<?>) Stats.sma(series, num(3));
        print("sma3 " + format(sm.get(1)) + " " + entries(sm, 2, 4, 14));

        var alpha = number("0.3");
        var ew = (List<?>) Stats.ewma(series, alpha);
        print("ewma " + entries(ew, 0, 1, 4, 14));

        var d1 = (List<?>) Stats.diff(series, num(1));
        print("diff1 len " + format(num(d1.size())) + " " + entries(d1, 0, 1, 13));

        print("acf " + entries((List<?>) Stats.acf(series, num(5)), 0, 1, 3, 4));
        print("pacf " + entries((List<?>) Stats.pacf(series, num(5)), 0, 1, 4, 5));

        var se = (Map<?, ?>) Stats.ses(series, alpha, num(2));
        print("ses level " + entries((List<?>) se.get("level"), 14)
                + " fit12 " + entries((List<?>) se.get("fitted"), 1, 2));
        print("ses sse " + rounded(se.get("sse")) + " fc " + entries((List<?>) se.get("forecast"), 0, 1));

        var hs = integers(10, 12, 14, 16, 18, 20);
        var ho = (Map<?, ?>) Stats.holt(hs, number("0.5"), number("0.3"), num(3));
        print("holt level " + entries((List<?>) ho.get("level"), 5)
                + " trend " + entries((List<?>) ho.get("trend"), 5));
        print("holt fc " + entries((List<?>) ho.get("forecast"), 0, 1, 2));

        var ws = integers(10, 20, 30, 40, 12, 22, 32, 42, 14, 24, 34, 44, 16, 26, 36, 46);
        var hw = (Map<?, ?>) Stats.holtWinters(ws, number("0.5"), number("0.3"), number("0.2"), num(4), num(4));
        print("hw level " + rounded(hw.get("level")) + " trend " + rounded(hw.get("trend")));
        print("hw fc " + entries((List<?>) hw.get("forecast"), 0, 1, 2, 3));
        print("hw fit " + entries((List<?>) hw.get("fitted"), 4, 5));

        print("guard_sma " + format(Stats.sma(series, num(0))));
        print("guard_ewma " + format(Stats.ewma(series, number("1.5"))));
        print("guard_acf " + format(Stats.acf(series, num(20))));
        print("guard_hw " + format(Stats.holtWinters(ws, number("0.5"), number("0.3"), number("0.2"), num(10), num(4))));
    }

    private static List<GbNumber> integers(long... values) {
        return Arrays.stream(values).mapToObj(GbNumber::integer).toList();
    }

    private static String entries(List<?> values, int... indexes) {
        var line = new StringJoiner(" ");
        for (int index : indexes) {
            line.add(rounded(values.get(index)));
        }
        return line.toString();
    }

    private static String rounded(Object value) {
        return format(((GbNumber) value).round(6));
    }
}
