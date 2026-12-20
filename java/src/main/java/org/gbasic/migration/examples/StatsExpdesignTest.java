package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsExpdesignTest {
    private StatsExpdesignTest() {}

    public static void main(String[] args) {
        var cells = List.of(List.of(List.of(num(12), num(14), num(11)),
                List.of(num(20), num(19), num(22)),
                List.of(num(15), num(16), num(14))),
                List.of(List.of(num(18), num(17), num(19)),
                List.of(num(25), num(24), num(26)),
                List.of(num(21), num(20), num(23))));
        var aw = Stats.anovaTwoway(cells);
        print("twoway A f " + rounded(field(field(aw, "a"), "statistic"), 6)
                + " p " + rounded(field(field(aw, "a"), "p_value"), 6));
        print("twoway B f " + rounded(field(field(aw, "b"), "statistic"), 6)
                + " p " + rounded(field(field(aw, "b"), "p_value"), 6));
        print("twoway AB f " + rounded(field(field(aw, "interaction"), "statistic"), 6)
                + " p " + rounded(field(field(aw, "interaction"), "p_value"), 6));

        var rm = List.of(List.of(num(10), num(12), num(13)),
                List.of(num(9), num(11), num(11)),
                List.of(num(11), num(12), num(15)),
                List.of(num(8), num(10), num(11)),
                List.of(num(12), num(13), num(14)));
        var ra = Stats.anovaRepeated(rm);
        print("rm f " + rounded(field(ra, "statistic"), 6) + " df1 " + format(field(ra, "df1"))
                + " df2 " + format(field(ra, "df2")) + " p " + rounded(field(ra, "p_value"), 6)
                + " peta " + rounded(field(ra, "partial_eta2"), 6));

        var fr = Stats.friedman(rm);
        print("friedman stat " + rounded(field(fr, "statistic"), 6) + " df " + format(field(fr, "df"))
                + " p " + rounded(field(fr, "p_value"), 6));

        var groups = List.of(List.of(num(24), num(26), num(25), num(23), num(27)),
                List.of(num(30), num(31), num(29), num(32), num(28)),
                List.of(num(20), num(22), num(19), num(21), num(23)));
        var tk = Stats.tukeyHsd(groups);
        for (Object row : (List<?>) tk) {
            print("tukey " + format(field(row, "group1")) + "-" + format(field(row, "group2"))
                    + " md " + rounded(field(row, "mean_diff"), 6)
                    + " padj " + rounded(field(row, "p_adj"), 6)
                    + " ci " + rounded(field(row, "ci_low"), 6)
                    + " " + rounded(field(row, "ci_high"), 6) + " reject " + format(field(row, "reject")));
        }

        print("guard_twoway " + format(Stats.anovaTwoway(List.of(List.of(List.of(num(1), num(2)), List.of(num(3), num(4)))))));
        print("guard_rm " + format(Stats.anovaRepeated(List.of(List.of(num(1), num(2), num(3))))));
        print("guard_tukey " + format(Stats.tukeyHsd(List.of(List.of(num(1), num(2), num(3))))));
    }

    private static Object field(Object record, String name) {
        return ((Map<?, ?>) record).get(name);
    }

    private static String rounded(Object number, int places) {
        return format(((GbNumber) number).round(places));
    }
}
