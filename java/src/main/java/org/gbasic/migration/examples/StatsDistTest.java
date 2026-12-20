package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsDistTest {
    private StatsDistTest() {}

    public static void main(String[] args) {
        print("t_pdf_0_10 " + rounded(Stats.tPdf(num(0), num(10)), 6));
        print("t_pdf_2_10 " + rounded(Stats.tPdf(num(2), num(10)), 6));
        print("t_cdf_2_10 " + rounded(Stats.tCdf(num(2), num(10)), 6));
        print("t_cdf_m15_5 " + rounded(Stats.tCdf(parse("-1.5"), num(5)), 6));
        print("t_cdf_0_7 " + rounded(Stats.tCdf(num(0), num(7)), 6));
        print("t_q975_10 " + rounded(Stats.tQuantile(parse("0.975"), num(10)), 6));
        print("t_q025_10 " + rounded(Stats.tQuantile(parse("0.025"), num(10)), 6));
        print("t_q500_10 " + rounded(Stats.tQuantile(parse("0.5"), num(10)), 6));
        print("t_roundtrip " + rounded(Stats.tQuantile(Stats.tCdf(parse("1.3"), num(8)), num(8)), 6));
        print("t_cdf_df0 " + format(Stats.tCdf(num(2), num(0))));
        print("t_q_oob " + format(Stats.tQuantile(parse("1.5"), num(10))));
        print("chi2_pdf_2_3 " + rounded(Stats.chi2Pdf(num(2), num(3)), 6));
        print("chi2_cdf_7_3 " + rounded(Stats.chi2Cdf(num(7), num(3)), 6));
        print("chi2_cdf_0_3 " + rounded(Stats.chi2Cdf(num(0), num(3)), 6));
        print("chi2_q95_3 " + rounded(Stats.chi2Quantile(parse("0.95"), num(3)), 6));
        print("chi2_q05_10 " + rounded(Stats.chi2Quantile(parse("0.05"), num(10)), 6));
        print("chi2_q500_1 " + rounded(Stats.chi2Quantile(parse("0.5"), num(1)), 6));
        print("chi2_cdf_k0 " + format(Stats.chi2Cdf(num(5), num(0))));
        print("f_pdf_1_5_10 " + rounded(Stats.fPdf(num(1), num(5), num(10)), 6));
        print("f_cdf_3_5_10 " + rounded(Stats.fCdf(num(3), num(5), num(10)), 6));
        print("f_q95_5_10 " + rounded(Stats.fQuantile(parse("0.95"), num(5), num(10)), 6));
        print("f_q99_2_20 " + rounded(Stats.fQuantile(parse("0.99"), num(2), num(20)), 6));
        print("f_cdf_neg " + rounded(Stats.fCdf(num(-1), num(5), num(10)), 6));
        print("f_cdf_d0 " + format(Stats.fCdf(num(3), num(0), num(10))));
        print("binom_pmf_3_10_5 " + rounded(Stats.binomPmf(num(3), num(10), parse("0.5")), 6));
        print("binom_pmf_0_10_5 " + rounded(Stats.binomPmf(num(0), num(10), parse("0.5")), 6));
        print("binom_pmf_10_10_5 " + rounded(Stats.binomPmf(num(10), num(10), parse("0.5")), 6));
        print("binom_cdf_3_10_5 " + rounded(Stats.binomCdf(num(3), num(10), parse("0.5")), 6));
        print("binom_cdf_6_20_3 " + rounded(Stats.binomCdf(num(6), num(20), parse("0.3")), 6));
        print("binom_q50_10_5 " + format(Stats.binomQuantile(parse("0.5"), num(10), parse("0.5"))));
        print("binom_q95_20_3 " + format(Stats.binomQuantile(parse("0.95"), num(20), parse("0.3"))));
        print("binom_pmf_oob " + format(Stats.binomPmf(num(3), num(10), parse("1.5"))));
        print("pois_pmf_2_3 " + rounded(Stats.poisPmf(num(2), num(3)), 6));
        print("pois_pmf_0_3 " + rounded(Stats.poisPmf(num(0), num(3)), 6));
        print("pois_cdf_2_3 " + rounded(Stats.poisCdf(num(2), num(3)), 6));
        print("pois_cdf_8_10 " + rounded(Stats.poisCdf(num(8), num(10)), 6));
        print("pois_q50_3 " + format(Stats.poisQuantile(parse("0.5"), num(3))));
        print("pois_q95_10 " + format(Stats.poisQuantile(parse("0.95"), num(10))));
        print("pois_cdf_neg " + format(Stats.poisCdf(num(2), num(-3))));
    }

    private static String rounded(Object value, int places) {
        return GbPrint.format(((GbNumber) value).round(places));
    }
}
