package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsCorrelationTest {
    private StatsCorrelationTest() {}

    public static void main(String[] args) {
        var x = List.of(num(10), num(8), num(13), num(9), num(11), num(14), num(6), num(4), num(12), num(7), num(5));
        var y = List.of(parse("8.04"), parse("6.95"), parse("7.58"), parse("8.81"), parse("8.33"), parse("9.96"),
                parse("7.24"), parse("4.26"), parse("10.84"), parse("4.82"), parse("5.68"));
        var z = List.of(num(2), num(1), num(4), num(3), num(6), num(5), num(8), num(7), num(10), num(9), num(11));
        var sp = Stats.spearman(x, y);
        print("spearman rho " + rounded(field(sp, "rho"), 6) + " p " + rounded(field(sp, "p_value"), 6));
        var kt = Stats.kendallTau(x, y);
        print("kendall tau " + rounded(field(kt, "tau"), 6) + " p " + rounded(field(kt, "p_value"), 6));
        var pc = Stats.partialCorrelation(x, y, z);
        print("partial r " + rounded(field(pc, "r"), 6) + " p " + rounded(field(pc, "p_value"), 6));
        var b = List.of(num(0), num(1), num(0), num(1), num(1), num(0), num(1), num(0), num(1), num(0), num(1));
        var pb = Stats.pointBiserial(b, y);
        print("pbis r " + rounded(field(pb, "r"), 6) + " p " + rounded(field(pb, "p_value"), 6));
        var cv = Stats.cramersV(List.of(List.of(num(10), num(20), num(30)), List.of(num(6), num(9), num(17))));
        print("cramers v " + rounded(field(cv, "v"), 6) + " chi2 " + rounded(field(cv, "chi2"), 6) + " dof "
                + format(field(cv, "dof")));
        var hg = Stats.hedgesG(List.of(num(20), num(22), num(19), num(24), num(25)),
                List.of(num(18), num(17), num(15), num(16), num(19)));
        print("hedges d " + rounded(field(hg, "d"), 6) + " g " + rounded(field(hg, "g"), 6));
        var orr = Stats.oddsRatio(List.of(List.of(num(20), num(30)), List.of(num(15), num(35))));
        print("odds or " + rounded(field(orr, "odds_ratio"), 6) + " ci " + rounded(field(orr, "ci_low"), 6) + " "
                + rounded(field(orr, "ci_high"), 6));
        var es = Stats.etaSquared(List.of(List.of(num(1), num(2), num(3), num(4)),
                List.of(num(3), num(4), num(5), num(6)), List.of(num(5), num(6), num(7), num(9))));
        print("eta " + rounded(field(es, "eta_squared"), 6) + " omega " + rounded(field(es, "omega_squared"), 6));
        var three = List.of(num(1), num(2), num(3));
        print("guard_len " + format(Stats.spearman(three, List.of(num(1), num(2)))));
        print("guard_small " + format(Stats.partialCorrelation(three, three, three)));
        print("guard_or " + format(Stats.oddsRatio(List.of(List.of(num(1), num(0)), List.of(num(3), num(4))))));
    }

    private static String rounded(Object value, int places) {
        return GbPrint.format(((GbNumber) value).round(places));
    }

    private static Object field(Object record, String name) {
        return ((Map<?, ?>) record).get(name);
    }
}
