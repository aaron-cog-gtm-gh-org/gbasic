package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StatsDistributionTest {
    @Test
    void normalGoldens() throws Exception {
        GoldenTestSupport.assertStdout("examples/stats_normal_test.bas", args -> {
            line("pdf0", Stats.normalPdf(0, 0, 1), 9);
            line("cdf0", Stats.normalCdf(0, 0, 1), 9);
            line("cdf1", Stats.normalCdf(1, 0, 1), 9);
            line("cdf196", Stats.normalCdf(1.959963985, 0, 1), 6);
            line("q975", Stats.normalQuantile(0.975, 0, 1), 6);
            line("q500", Stats.normalQuantile(0.5, 0, 1), 9);
            line("q025", Stats.normalQuantile(0.025, 0, 1), 6);
            line("roundtrip", Stats.normalQuantile(value(Stats.normalCdf(1.3, 0, 1)), 0, 1), 9);
            line("iq_cdf115", Stats.normalCdf(115, 100, 15), 9);
            line("iq_q90", Stats.normalQuantile(0.9, 100, 15), 6);
            line("z115", Stats.zscore(115, 100, 15), 9);
            line("badsigma", Stats.normalPdf(0, 0, 0), 9);
            line("badp", Stats.normalQuantile(1.5, 0, 1), 9);
        });
    }

    @Test
    void classicalDistributionGoldens() throws Exception {
        GoldenTestSupport.assertStdout("examples/stats_dist_test.bas", args -> {
            line("t_pdf_0_10", Stats.tPdf(0, 10), 6);
            line("t_pdf_2_10", Stats.tPdf(2, 10), 6);
            line("t_cdf_2_10", Stats.tCdf(2, 10), 6);
            line("t_cdf_m15_5", Stats.tCdf(-1.5, 5), 6);
            line("t_cdf_0_7", Stats.tCdf(0, 7), 6);
            line("t_q975_10", Stats.tQuantile(0.975, 10), 6);
            line("t_q025_10", Stats.tQuantile(0.025, 10), 6);
            line("t_q500_10", Stats.tQuantile(0.5, 10), 6);
            line("t_roundtrip", Stats.tQuantile(value(Stats.tCdf(1.3, 8)), 8), 6);
            line("t_cdf_df0", Stats.tCdf(2, 0), 6);
            line("t_q_oob", Stats.tQuantile(1.5, 10), 6);
            line("chi2_pdf_2_3", Stats.chi2Pdf(2, 3), 6);
            line("chi2_cdf_7_3", Stats.chi2Cdf(7, 3), 6);
            line("chi2_cdf_0_3", Stats.chi2Cdf(0, 3), 6);
            line("chi2_q95_3", Stats.chi2Quantile(0.95, 3), 6);
            line("chi2_q05_10", Stats.chi2Quantile(0.05, 10), 6);
            line("chi2_q500_1", Stats.chi2Quantile(0.5, 1), 6);
            line("chi2_cdf_k0", Stats.chi2Cdf(5, 0), 6);
            line("f_pdf_1_5_10", Stats.fPdf(1, 5, 10), 6);
            line("f_cdf_3_5_10", Stats.fCdf(3, 5, 10), 6);
            line("f_q95_5_10", Stats.fQuantile(0.95, 5, 10), 6);
            line("f_q99_2_20", Stats.fQuantile(0.99, 2, 20), 6);
            line("f_cdf_neg", Stats.fCdf(-1, 5, 10), 6);
            line("f_cdf_d0", Stats.fCdf(3, 0, 10), 6);
            line("binom_pmf_3_10_5", Stats.binomPmf(3, 10, 0.5), 6);
            line("binom_pmf_0_10_5", Stats.binomPmf(0, 10, 0.5), 6);
            line("binom_pmf_10_10_5", Stats.binomPmf(10, 10, 0.5), 6);
            line("binom_cdf_3_10_5", Stats.binomCdf(3, 10, 0.5), 6);
            line("binom_cdf_6_20_3", Stats.binomCdf(6, 20, 0.3), 6);
            line("binom_q50_10_5", Stats.binomQuantile(0.5, 10, 0.5), 6);
            line("binom_q95_20_3", Stats.binomQuantile(0.95, 20, 0.3), 6);
            line("binom_pmf_oob", Stats.binomPmf(3, 10, 1.5), 6);
            line("pois_pmf_2_3", Stats.poisPmf(2, 3), 6);
            line("pois_pmf_0_3", Stats.poisPmf(0, 3), 6);
            line("pois_cdf_2_3", Stats.poisCdf(2, 3), 6);
            line("pois_cdf_8_10", Stats.poisCdf(8, 10), 6);
            line("pois_q50_3", Stats.poisQuantile(0.5, 3), 6);
            line("pois_q95_10", Stats.poisQuantile(0.95, 10), 6);
            line("pois_cdf_neg", Stats.poisCdf(2, -3), 6);
        });
    }

    @Test
    void expandedDistributionGoldens() throws Exception {
        GoldenTestSupport.assertStdout("examples/stats_distribution_test.bas", args -> {
            var warnings = new ArrayList<Integer>();
            triplet("uniform pdf", Stats.uniformPdf(num(5), num(2), num(8), warnings::add),
                    Stats.uniformCdf(num(5), num(2), num(8), warnings::add),
                    Stats.uniformQuantile(GbNumber.parse("0.3"), num(2), num(8), warnings::add));
            triplet("expon pdf", Stats.exponPdf(3, 0.5), Stats.exponCdf(3, 0.5), Stats.exponQuantile(0.7, 0.5));
            triplet("gamma pdf", Stats.gammaPdf(2, 2.5, GbNumber.parse("1.5")), Stats.gammaCdf(2, 2.5, 1.5),
                    Stats.gammaQuantile(0.9, 2.5, 1.5));
            triplet("beta pdf", Stats.betaPdf(0.3, 2, 5), Stats.betaCdf(0.3, 2, 5), Stats.betaQuantile(0.8, 2, 5));
            triplet("lognormal pdf", Stats.lognormalPdf(2, 0.5, 0.75), Stats.lognormalCdf(2, 0.5, 0.75),
                    Stats.lognormalQuantile(0.6, 0.5, 0.75));
            triplet("weibull pdf", Stats.weibullPdf(1.5, 1.5, 2), Stats.weibullCdf(1.5, 1.5, 2),
                    Stats.weibullQuantile(0.5, 1.5, 2));
            triplet("negbinom pmf", Stats.negbinomPmf(3, 5, 0.4), Stats.negbinomCdf(3, 5, 0.4),
                    Stats.negbinomQuantile(0.5, 5, 0.4));
            line("guard_uniform", Stats.uniformPdf(num(5), num(8), num(2), warnings::add), 6);
            line("guard_gamma", Stats.gammaCdf(2, 0, 1.5), 6);
            line("guard_negbinom", Stats.negbinomPmf(3, 5, 1.5), 6);
            assertEquals(0, warnings.size());
        });
    }

    @Test
    void supportAndParameterBoundariesAndExactUniform() {
        var warnings = new ArrayList<Integer>();
        var lower = GbNumber.parse("0.100000000000000001");
        var upper = GbNumber.parse("0.100000000000000003");
        assertEquals("0.100000000000000002", GbPrint.format(
                Stats.uniformQuantile(GbNumber.parse("0.5"), lower, upper, warnings::add)));
        assertEquals("0.100000000000000001", GbPrint.format(Stats.uniformQuantile(num(0), lower, upper, warnings::add)));
        assertSame(UNKNOWN, Stats.chi2Pdf(0, 1));
        assertEquals("0.5", GbPrint.format(Stats.chi2Pdf(0, 2)));
        assertEquals("1", GbPrint.format(Stats.fPdf(0, 2, 5)));
        assertSame(UNKNOWN, Stats.gammaPdf(0, 0.5, num(2)));
        var rate = GbNumber.parse("1.000000000000000001");
        assertSame(rate, Stats.gammaPdf(0, 1, rate));
        assertSame(UNKNOWN, Stats.betaPdf(1, 2, 0.5));
        assertSame(UNKNOWN, Stats.weibullPdf(0, 0.5, 2));
        assertSame(UNKNOWN, Stats.exponQuantile(1, 2));
        assertEquals("0", GbPrint.format(Stats.lognormalPdf(0, 0, 1)));
        assertEquals("1", GbPrint.format(Stats.binomPmf(3, 3, 1)));
        assertEquals("1", GbPrint.format(Stats.poisPmf(0.5, 0)));
        assertEquals("log of a non-positive number",
                assertThrows(GbError.class, () -> Stats.negbinomPmf(0, 3, 1)).getMessage());
    }

    private static double value(Object n) {
        return ((GbNumber) n).doubleValue();
    }

    private static String rounded(Object value, int places) {
        return GbPrint.format(value instanceof GbNumber n ? n.round(places) : value);
    }

    private static void line(String label, Object value, int places) {
        GbPrint.print(label + " " + rounded(value, places));
    }

    private static void triplet(String label, Object pdf, Object cdf, Object quantile) {
        GbPrint.print(label + " " + rounded(pdf, 6) + " cdf " + rounded(cdf, 6) + " q " + rounded(quantile, 6));
    }
}
