package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsDistributionTest {
    private StatsDistributionTest() {}

    public static void main(String[] args) {
        print("uniform pdf " + rounded(Stats.uniformPdf(num(5), num(2), num(8)), 6) + " cdf "
                + rounded(Stats.uniformCdf(num(5), num(2), num(8)), 6) + " q "
                + rounded(Stats.uniformQuantile(parse("0.3"), num(2), num(8)), 6));
        print("expon pdf " + rounded(Stats.exponPdf(num(3), parse("0.5")), 6) + " cdf "
                + rounded(Stats.exponCdf(num(3), parse("0.5")), 6) + " q "
                + rounded(Stats.exponQuantile(parse("0.7"), parse("0.5")), 6));
        print("gamma pdf " + rounded(Stats.gammaPdf(num(2), parse("2.5"), parse("1.5")), 6) + " cdf "
                + rounded(Stats.gammaCdf(num(2), parse("2.5"), parse("1.5")), 6) + " q "
                + rounded(Stats.gammaQuantile(parse("0.9"), parse("2.5"), parse("1.5")), 6));
        print("beta pdf " + rounded(Stats.betaPdf(parse("0.3"), num(2), num(5)), 6) + " cdf "
                + rounded(Stats.betaCdf(parse("0.3"), num(2), num(5)), 6) + " q "
                + rounded(Stats.betaQuantile(parse("0.8"), num(2), num(5)), 6));
        print("lognormal pdf " + rounded(Stats.lognormalPdf(num(2), parse("0.5"), parse("0.75")), 6) + " cdf "
                + rounded(Stats.lognormalCdf(num(2), parse("0.5"), parse("0.75")), 6) + " q "
                + rounded(Stats.lognormalQuantile(parse("0.6"), parse("0.5"), parse("0.75")), 6));
        print("weibull pdf " + rounded(Stats.weibullPdf(parse("1.5"), parse("1.5"), num(2)), 6) + " cdf "
                + rounded(Stats.weibullCdf(parse("1.5"), parse("1.5"), num(2)), 6) + " q "
                + rounded(Stats.weibullQuantile(parse("0.5"), parse("1.5"), num(2)), 6));
        print("negbinom pmf " + rounded(Stats.negbinomPmf(num(3), num(5), parse("0.4")), 6) + " cdf "
                + rounded(Stats.negbinomCdf(num(3), num(5), parse("0.4")), 6) + " q "
                + format(Stats.negbinomQuantile(parse("0.5"), num(5), parse("0.4"))));
        print("guard_uniform " + format(Stats.uniformPdf(num(5), num(8), num(2))));
        print("guard_gamma " + format(Stats.gammaCdf(num(2), num(0), parse("1.5"))));
        print("guard_negbinom " + format(Stats.negbinomPmf(num(3), num(5), parse("1.5"))));
    }

    private static String rounded(Object value, int places) {
        return GbPrint.format(((GbNumber) value).round(places));
    }
}
