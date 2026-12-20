package org.gbasic.migration.examples;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsReliabilityTest {
    private StatsReliabilityTest() {}

    public static void main(String[] args) {
        var items = List.of(integers(4, 3, 4, 3), integers(5, 4, 5, 5), integers(3, 2, 3, 2),
                integers(4, 4, 3, 4), integers(2, 1, 2, 1), integers(5, 5, 4, 5),
                integers(3, 3, 3, 2), integers(1, 2, 1, 1));
        var ca = (Map<?, ?>) Stats.cronbachAlpha(items);
        print("cronbach alpha " + rounded(ca, "alpha") + " items " + format(ca.get("n_items"))
                + " subj " + format(ca.get("n_subjects")));

        var r1 = integers(1, 2, 3, 1, 2, 3, 3, 2, 1, 1, 2, 3, 1, 1, 2);
        var r2 = integers(1, 2, 3, 1, 2, 2, 3, 2, 1, 2, 2, 3, 1, 1, 3);
        var ck = (Map<?, ?>) Stats.cohensKappa(r1, r2);
        print("kappa " + rounded(ck, "kappa") + " po " + rounded(ck, "po") + " pe " + rounded(ck, "pe"));

        var sf = List.of(integers(9, 2, 5, 8), integers(6, 1, 3, 2), integers(8, 4, 6, 8),
                integers(7, 1, 2, 6), integers(10, 5, 6, 9), integers(6, 2, 4, 7));
        var ic = (Map<?, ?>) Stats.icc(sf);
        print("icc1 " + rounded(ic, "icc1") + " icc2 " + rounded(ic, "icc2") + " icc3 " + rounded(ic, "icc3"));
        print("icc1k " + rounded(ic, "icc1k") + " icc2k " + rounded(ic, "icc2k") + " icc3k " + rounded(ic, "icc3k"));

        var data = List.of(
                List.of(num(1), num(2), num(3), num(3), num(2), num(1), num(4), num(1), num(2), UNKNOWN, UNKNOWN, UNKNOWN),
                List.of(num(1), num(2), num(3), num(3), num(2), num(2), num(4), num(1), num(2), num(5), UNKNOWN, num(3)),
                List.of(UNKNOWN, num(3), num(3), num(3), num(2), num(3), num(4), num(2), num(2), num(5), num(1), UNKNOWN),
                List.of(num(1), num(2), num(3), num(3), num(2), num(4), num(4), num(1), num(2), num(5), num(1), UNKNOWN));
        for (String level : List.of("nominal", "interval", "ordinal")) {
            print("kripp " + level + " " + rounded((Map<?, ?>) Stats.krippendorffAlpha(data, level), "alpha"));
        }

        print("guard_cronbach " + format(Stats.cronbachAlpha(List.of(integers(1, 2)))));
        print("guard_kappa " + format(Stats.cohensKappa(integers(1, 2), integers(1))));
        print("guard_icc " + format(Stats.icc(List.of(integers(1, 2)))));
    }

    private static List<GbNumber> integers(long... values) {
        return Arrays.stream(values).mapToObj(GbNumber::integer).toList();
    }

    private static String rounded(Map<?, ?> record, String field) {
        return format(((GbNumber) record.get(field)).round(6));
    }
}
