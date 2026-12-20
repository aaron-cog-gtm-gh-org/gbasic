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
import static org.gbasic.migration.runtime.GbValues.numEquals;

public final class StatsClusterTest {
    private StatsClusterTest() {}

    public static void main(String[] args) {
        Stats.seedRandom(num(12345));
        var obs = List.of(num(10), num(12), num(11), num(13), num(12), num(11), num(100), num(12), num(10), num(11));
        var zo = Stats.zscoreOutliers(obs, parse("2.5"));
        print("zscore idx " + format(item(field(zo, "indices"), 0)) + " val " + format(item(field(zo, "values"), 0))
                + " score " + rounded(item(field(zo, "scores"), 6), 6));
        print("zscore mean " + rounded(field(zo, "mean"), 6) + " stdev " + rounded(field(zo, "stdev"), 6)
                + " count " + ((List<?>) field(zo, "indices")).size());
        var io = Stats.iqrOutliers(obs, parse("1.5"));
        print("iqr idx " + format(item(field(io, "indices"), 0)) + " val " + format(item(field(io, "values"), 0))
                + " lo " + rounded(field(io, "lower"), 6) + " hi " + rounded(field(io, "upper"), 6));
        var dk = List.of(
                List.of(num(1), num(1)), List.of(parse("1.5"), num(2)), List.of(num(1), parse("0.5")),
                List.of(num(8), num(8)), List.of(num(9), num(9)), List.of(parse("8.5"), parse("7.5")),
                List.of(num(1), num(8)), List.of(parse("1.5"), num(9)), List.of(parse("0.5"), parse("8.5")));
        var km = Stats.kmeans(dk, num(3), num(100));
        print("km inertia " + rounded(field(km, "inertia"), 6) + " iters " + format(field(km, "iterations"))
                + " conv " + format(field(km, "converged")));
        var s0 = "grpA " + sameLabel(km, 0, 1) + " " + sameLabel(km, 1, 2);
        var s1 = "grpB " + sameLabel(km, 3, 4) + " " + sameLabel(km, 4, 5);
        var s2 = "grpC " + sameLabel(km, 6, 7) + " " + sameLabel(km, 7, 8);
        print(s0 + " " + s1 + " " + s2);
        var dh = List.of(
                pair("0", "0"), pair("0.7", "1.3"), pair("1.4", "0.5"),
                pair("8.1", "8.7"), pair("9.4", "7.2"), pair("7.3", "9.5"),
                pair("0.3", "8.2"), pair("1.6", "9.6"), pair("0.9", "7.1"));
        var methods = List.of("single", "complete", "average");
        for (String method : methods) {
            var model = Stats.hierarchical(dh, method);
            var merges = new StringBuilder(method);
            for (Object merge : (List<?>) field(model, "merges")) {
                merges.append(" [").append(format(item(merge, 0))).append(',')
                        .append(format(item(merge, 1))).append(',').append(rounded(item(merge, 2), 6)).append(']');
            }
            print(merges.toString());
            var labels = new StringBuilder("  cut3");
            for (Object label : (List<?>) Stats.cutTree(model, num(3))) {
                labels.append(' ').append(format(label));
            }
            print(labels.toString());
        }
        var dp = List.of(
                pair("2.5", "2.4"), pair("0.5", "0.7"), pair("2.2", "2.9"), pair("1.9", "2.2"), pair("3.1", "3.0"),
                pair("2.3", "2.7"), pair("2.0", "1.6"), pair("1.0", "1.1"), pair("1.5", "1.6"), pair("1.1", "0.9"));
        var pc = Stats.pca(dp, num(2));
        print("pca mean " + rounded(item(field(pc, "mean"), 0), 6) + " " + rounded(item(field(pc, "mean"), 1), 6));
        print("pca var " + rounded(item(field(pc, "explained_variance"), 0), 6) + " "
                + rounded(item(field(pc, "explained_variance"), 1), 6));
        print("pca ratio " + rounded(item(field(pc, "explained_variance_ratio"), 0), 6) + " "
                + rounded(item(field(pc, "explained_variance_ratio"), 1), 6));
        print("pca comp0 " + rounded(item(item(field(pc, "components"), 0), 0), 6) + " "
                + rounded(item(item(field(pc, "components"), 0), 1), 6));
        print("pca comp1 " + rounded(item(item(field(pc, "components"), 1), 0), 6) + " "
                + rounded(item(item(field(pc, "components"), 1), 1), 6));
        print("pca score0 " + rounded(item(item(field(pc, "scores"), 0), 0), 6) + " "
                + rounded(item(item(field(pc, "scores"), 0), 1), 6));
        print("pca score1 " + rounded(item(item(field(pc, "scores"), 1), 0), 6) + " "
                + rounded(item(item(field(pc, "scores"), 1), 1), 6));
        print("pca score2 " + rounded(item(item(field(pc, "scores"), 2), 0), 6) + " "
                + rounded(item(item(field(pc, "scores"), 2), 1), 6));
        print("guard_km " + format(Stats.kmeans(dk, num(0), num(10))));
        print("guard_pca " + format(Stats.pca(dp, num(5))));
        print("guard_hier " + format(Stats.hierarchical(dh, "ward")));
    }

    private static String rounded(Object value, int places) {
        return GbPrint.format(((GbNumber) value).round(places));
    }

    private static Object field(Object record, String name) {
        return ((Map<?, ?>) record).get(name);
    }

    private static Object item(Object array, int index) {
        return ((List<?>) array).get(index);
    }

    private static List<GbNumber> pair(String x, String y) {
        return List.of(parse(x), parse(y));
    }

    private static boolean sameLabel(Object model, int first, int second) {
        Object labels = field(model, "labels");
        return numEquals((GbNumber) item(labels, first), (GbNumber) item(labels, second));
    }
}
