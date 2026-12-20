package org.gbasic.migration.examples;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsEconTest {
    private StatsEconTest() {}

    public static void main(String[] args) {
        var x = dataset("""
                10.0 10.5 10.2 10.8 11.0 10.6 11.3 11.1 11.6 11.4 12.0 11.8 12.3 12.1 12.6 12.4 13.0 12.7 13.2
                13.5 13.1 13.8 13.6 14.1 14.4
                """);
        var ad = Stats.adfTest(x, num(1), "c");
        print("adf_c stat " + rounded(field(ad, "statistic"), 4)
                + " p " + rounded(field(ad, "p_value"), 4)
                + " crit5 " + rounded(field(ad, "crit_5"), 3));
        var adct = Stats.adfTest(x, num(1), "ct");
        print("adf_ct stat " + rounded(field(adct, "statistic"), 4)
                + " p " + rounded(field(adct, "p_value"), 5));

        var e = dataset("""
                0.5 -0.3 0.2 -0.6 0.4 -0.1 0.3 -0.5 0.6 -0.2 0.1 -0.4 0.5 -0.3 0.25 -0.15 0.35 -0.45 0.55 -0.25
                """);
        var lb = Stats.ljungBox(e, num(4));
        print("ljung_box Q " + rounded(field(lb, "statistic"), 3)
                + " p " + rounded(field(lb, "p_value"), 6));
        print("durbin_watson " + rounded(Stats.durbinWatson(e), 4));
        var al = Stats.archLm(e, num(2));
        print("arch_lm stat " + rounded(field(al, "statistic"), 4)
                + " p " + rounded(field(al, "p_value"), 4));

        var yy = dataset("""
                2.1 3.4 2.8 4.1 3.0 5.2 3.3 4.8 2.5 3.9 4.4 5.5 4.0 5.8 4.6 6.1
                """);
        var xx = dataset("""
                1.0 2.0 1.5 3.0 2.2 3.5 1.8 3.1 1.2 2.7 2.9 3.8 2.4 4.0 3.2 4.3
                """);
        var reg = Stats.ols(yy, List.of(xx));
        var bp = Stats.breuschPagan(field(reg, "residuals"), List.of(xx));
        print("breusch_pagan stat " + rounded(field(bp, "statistic"), 4)
                + " p " + rounded(field(bp, "p_value"), 4));
        var nw = Stats.neweyWest(yy, List.of(xx), num(2));
        print("newey_west b1 " + rounded(at(field(nw, "coefficients"), 1), 4)
                + " se1 " + rounded(at(field(nw, "std_errors"), 1), 4));

        var prices = dataset("""
                100.0 102.0 101.0 105.0 103.0 108.0 107.0 110.0 106.0 112.0 111.0 115.0
                """);
        var sr = Stats.simpleReturns(prices);
        print("cumret " + rounded(Stats.cumulativeReturn(sr), 4));
        print("sharpe " + rounded(Stats.sharpeRatio(sr, parse("0.0"), num(252)), 3));
        print("sortino " + rounded(Stats.sortinoRatio(sr, parse("0.0"), num(252)), 3));
        var md = Stats.maxDrawdown(prices);
        print("maxdd " + rounded(field(md, "max_drawdown"), 4) + " trough " + format(field(md, "trough")));
        print("var_hist " + rounded(Stats.valueAtRisk(sr, parse("0.05"), "historical"), 4));
        print("var_norm " + rounded(Stats.valueAtRisk(sr, parse("0.05"), "normal"), 4));
        print("cvar " + rounded(Stats.cvar(sr, parse("0.25")), 4));

        var asset = dataset("""
                0.02 -0.01 0.03 0.01 -0.02 0.04 0.00 0.02 -0.03 0.05 0.01 0.02
                """);
        var mkt = dataset("""
                0.01 -0.005 0.02 0.008 -0.01 0.025 0.002 0.012 -0.02 0.03 0.005 0.015
                """);
        var cp = Stats.capm(asset, mkt, parse("0.001"));
        print("capm alpha " + rounded(field(cp, "alpha"), 5)
                + " beta " + rounded(field(cp, "beta"), 4)
                + " r2 " + rounded(field(cp, "r_squared"), 4));
    }

    private static Object field(Object record, String name) {
        return ((Map<?, ?>) record).get(name);
    }

    private static Object at(Object array, int index) {
        return ((List<?>) array).get(index);
    }

    private static String rounded(Object number, int places) {
        return format(((GbNumber) number).round(places));
    }

    private static List<GbNumber> dataset(String literals) {
        return Arrays.stream(literals.strip().split("\\s+")).map(GbNumber::parse).toList();
    }
}
