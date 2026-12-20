package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsNormalTest {
    private StatsNormalTest() {}

    public static void main(String[] args) {
        print("pdf0 " + rounded(Stats.normalPdf(num(0), num(0), num(1)), 9));
        print("cdf0 " + rounded(Stats.normalCdf(num(0), num(0), num(1)), 9));
        print("cdf1 " + rounded(Stats.normalCdf(num(1), num(0), num(1)), 9));
        print("cdf196 " + rounded(Stats.normalCdf(parse("1.959963985"), num(0), num(1)), 6));
        print("q975 " + rounded(Stats.normalQuantile(parse("0.975"), num(0), num(1)), 6));
        print("q500 " + rounded(Stats.normalQuantile(parse("0.5"), num(0), num(1)), 9));
        print("q025 " + rounded(Stats.normalQuantile(parse("0.025"), num(0), num(1)), 6));

        print("roundtrip " + rounded(Stats.normalQuantile(Stats.normalCdf(parse("1.3"), num(0), num(1)), num(0), num(1)), 9));

        print("iq_cdf115 " + rounded(Stats.normalCdf(num(115), num(100), num(15)), 9));
        print("iq_q90 " + rounded(Stats.normalQuantile(parse("0.9"), num(100), num(15)), 6));
        print("z115 " + rounded(Stats.zscore(num(115), num(100), num(15)), 9));

        print("badsigma " + format(Stats.normalPdf(num(0), num(0), num(0))));
        print("badp " + format(Stats.normalQuantile(parse("1.5"), num(0), num(1))));
    }

    private static String rounded(Object number, int places) {
        return format(((GbNumber) number).round(places));
    }
}
