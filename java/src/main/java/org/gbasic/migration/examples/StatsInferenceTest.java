package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsInferenceTest {
    private StatsInferenceTest() {}

    public static void main(String[] args) {
        var xs = List.of(parse("5.1"), parse("4.9"), parse("6.2"), parse("5.7"), parse("5.5"), parse("6.1"), parse("4.8"), parse("5.9"));
        var a = List.of(num(23), num(25), num(21), num(30), num(28), num(26));
        var b = List.of(num(19), num(22), num(20), num(18), num(24), num(21));
        var pre = List.of(num(120), num(118), num(130), num(125), num(122));
        var post = List.of(num(115), num(116), num(128), num(119), num(121));
        var g1 = List.of(num(1), num(2), num(3), num(4), num(5), num(6));
        var g2 = List.of(num(2), num(4), num(6), num(8), num(10), num(12));
        var g3 = List.of(num(1), num(3), num(5), num(7), num(9), num(11));

        var r1 = Stats.tTest1sample(xs, parse("5.0"));
        print("t1 stat " + rounded(field(r1, "statistic"), 6) + " df " + format(field(r1, "df"))
                + " p " + rounded(field(r1, "p_value"), 6));
        var r2 = Stats.tTest2sample(a, b);
        print("t2 stat " + rounded(field(r2, "statistic"), 6) + " df " + format(field(r2, "df"))
                + " p " + rounded(field(r2, "p_value"), 6));
        var r3 = Stats.tTestWelch(a, b);
        print("welch stat " + rounded(field(r3, "statistic"), 6)
                + " df " + rounded(field(r3, "df"), 6) + " p " + rounded(field(r3, "p_value"), 6));
        var r4 = Stats.tTestPaired(pre, post);
        print("paired stat " + rounded(field(r4, "statistic"), 6) + " df " + format(field(r4, "df"))
                + " p " + rounded(field(r4, "p_value"), 6));

        print("cohend " + rounded(Stats.cohensD(a, b), 6));
        var ci = Stats.confidenceInterval(xs, parse("0.95"));
        print("ci mean " + rounded(field(ci, "mean"), 6) + " lo " + rounded(field(ci, "lower"), 6)
                + " hi " + rounded(field(ci, "upper"), 6));

        var av = Stats.anovaOneway(List.of(g1, g2, g3));
        print("anova F " + rounded(field(av, "statistic"), 6) + " dfb " + format(field(av, "df_between"))
                + " dfw " + format(field(av, "df_within")) + " p " + rounded(field(av, "p_value"), 6));

        var gof = Stats.chiSquareGof(List.of(num(18), num(22), num(20), num(25), num(15)), List.of(num(20), num(20), num(20), num(20), num(20)));
        print("gof stat " + rounded(field(gof, "statistic"), 6) + " df " + format(field(gof, "df"))
                + " p " + rounded(field(gof, "p_value"), 6));
        var ind = Stats.chiSquareIndependence(List.of(List.of(num(10), num(20), num(30)), List.of(num(6), num(9), num(17))));
        print("indep stat " + rounded(field(ind, "statistic"), 6) + " df " + format(field(ind, "df"))
                + " p " + rounded(field(ind, "p_value"), 6)
                + " e00 " + rounded(at(at(field(ind, "expected"), 0), 0), 6));

        var mw = Stats.mannWhitney(a, b);
        print("mw U " + rounded(field(mw, "u"), 6) + " p " + rounded(field(mw, "p_value"), 6));
        var wil = Stats.wilcoxon(pre, post);
        print("wil stat " + rounded(field(wil, "statistic"), 6)
                + " p " + rounded(field(wil, "p_value"), 6));
        var kw = Stats.kruskalWallis(List.of(g1, g2, g3));
        print("kw H " + rounded(field(kw, "statistic"), 6) + " df " + format(field(kw, "df"))
                + " p " + rounded(field(kw, "p_value"), 6));

        var pvals = List.of(parse("0.01"), parse("0.04"), parse("0.03"), parse("0.005"), parse("0.2"));
        var bf = Stats.bonferroni(pvals);
        print("bonf " + rounded(at(bf, 0), 6) + " " + rounded(at(bf, 1), 6)
                + " " + rounded(at(bf, 2), 6) + " " + rounded(at(bf, 3), 6)
                + " " + rounded(at(bf, 4), 6));
        var bh = Stats.benjaminiHochberg(pvals);
        print("bh " + rounded(at(bh, 0), 6) + " " + rounded(at(bh, 1), 6)
                + " " + rounded(at(bh, 2), 6) + " " + rounded(at(bh, 3), 6)
                + " " + rounded(at(bh, 4), 6));

        var yl = List.of(num(0), num(0), num(0), num(1), num(0), num(1), num(1), num(1), num(1), num(1));
        var x1 = List.of(num(1), num(2), num(3), num(4), num(5), num(6), num(7), num(8), num(9), num(10));
        var lr = Stats.logisticRegression(yl, x1);
        print("logit coef " + rounded(at(field(lr, "coefficients"), 0), 6)
                + " " + rounded(at(field(lr, "coefficients"), 1), 6));
        print("logit se " + rounded(at(field(lr, "std_errors"), 0), 6)
                + " " + rounded(at(field(lr, "std_errors"), 1), 6));
        print("logit z " + rounded(at(field(lr, "z_values"), 0), 6)
                + " " + rounded(at(field(lr, "z_values"), 1), 6));
        print("logit p " + rounded(at(field(lr, "p_values"), 0), 6)
                + " " + rounded(at(field(lr, "p_values"), 1), 6));
        print("logit ll " + rounded(field(lr, "log_likelihood"), 6)
                + " conv " + format(field(lr, "converged")));

        var yp = List.of(num(1), num(2), num(1), num(3), num(4), num(5), num(4), num(6), num(7), num(8));
        var xp = List.of(num(1), num(2), num(3), num(4), num(5), num(6), num(7), num(8), num(9), num(10));
        var pr = Stats.poissonRegression(yp, xp);
        print("pois coef " + rounded(at(field(pr, "coefficients"), 0), 6)
                + " " + rounded(at(field(pr, "coefficients"), 1), 6));
        print("pois se " + rounded(at(field(pr, "std_errors"), 0), 6)
                + " " + rounded(at(field(pr, "std_errors"), 1), 6));
        print("pois z " + rounded(at(field(pr, "z_values"), 0), 6)
                + " " + rounded(at(field(pr, "z_values"), 1), 6));
        print("pois p " + rounded(at(field(pr, "p_values"), 0), 6)
                + " " + rounded(at(field(pr, "p_values"), 1), 6));
        print("pois ll " + rounded(field(pr, "log_likelihood"), 6)
                + " conv " + format(field(pr, "converged")));

        print("guard_anova " + format(Stats.anovaOneway(List.of(List.of(num(1), num(2), num(3))))));
        print("guard_t " + format(Stats.tTest1sample(List.of(num(5)), num(0))));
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
}
