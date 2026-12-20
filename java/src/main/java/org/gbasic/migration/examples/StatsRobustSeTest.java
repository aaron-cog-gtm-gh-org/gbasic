package org.gbasic.migration.examples;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsRobustSeTest {
    private StatsRobustSeTest() {}

    public static void main(String[] args) {
        var x1 = decimals(
                "-0.052 -0.111 1.042 -1.257 0.745 -1.711 -0.206 -0.235 1.128 -0.013 -0.613 1.374",
                "1.611 -0.689 0.692 -0.448 0.162 0.257 -1.275 0.064 -1.062 -0.989 -0.458 -1.984",
                "-1.476 0.232 0.644 0.852 -0.464 0.697 1.568 1.179 -1.384 -1.747 0.403 1.244",
                "-0.024 0.953 0.245 0.224 0.297 0.221 -0.423 1.846 0.92 -0.558 -0.285 -1.041",
                "0.48 -1.427");
        var x2 = decimals(
                "2.659 0.983 2.414 2.392 1.997 0.732 2.458 1.403 2.217 1.382 2.592 2.106",
                "0.504 0.538 2.55 1.095 1.143 0.124 1.902 2.413 2.692 0.584 2.572 0.53",
                "1.121 1.147 1.712 1.533 1.587 1.57 2.796 0.74 0.625 2.448 0.912 2.026",
                "2.771 0.21 2.345 0.105 1.527 1.316 2.072 2.338 0.142 0.224 1.815 2.137",
                "0.452 1.844");
        var y = decimals(
                "-0.44 -0.25 0.212 1.185 0.797 -0.16 -0.827 1.779 -1.54 -0.172 0.034 0.052",
                "0.872 0.644 0.964 0.619 0.047 1.636 -2.501 -0.649 -2.329 0.275 -0.925 -2.461",
                "-0.698 -0.042 0.212 0.6 -0.607 -0.151 -0.942 2.9 -3.17 -1.16 0.269 0.1",
                "-1.322 1.625 -0.335 1.799 0.09 -0.171 -1.28 2.846 2.262 0.15 0.978 -0.602",
                "0.926 -0.361");
        var predictors = List.of(x1, x2);
        var h0 = fitAndPrintErrors(y, predictors, "HC0");
        fitAndPrintErrors(y, predictors, "HC1");
        fitAndPrintErrors(y, predictors, "HC2");
        var h3 = fitAndPrintErrors(y, predictors, "HC3");

        printRounded("coef", (List<?>) h0.get("coefficients"));
        var p = (List<?>) h3.get("p_values");
        printRounded("HC3 p", p.subList(1, 3));

        print("guard " + format(Stats.olsRobust(List.of(num(1), num(2)), List.of(List.of(num(1), num(2))), "HC1")));
    }

    private static List<GbNumber> decimals(String... groups) {
        return Arrays.stream(groups).flatMap(group -> Arrays.stream(group.split(" "))).map(GbNumber::parse).toList();
    }

    private static Map<?, ?> fitAndPrintErrors(List<GbNumber> y, List<List<GbNumber>> predictors, String hc) {
        var fit = (Map<?, ?>) Stats.olsRobust(y, predictors, hc);
        printRounded(hc + " se", (List<?>) fit.get("std_errors"));
        return fit;
    }

    private static void printRounded(String label, List<?> values) {
        var line = new StringJoiner(" ").add(label);
        for (Object value : values) {
            line.add(format(((GbNumber) value).round(5)));
        }
        print(line.toString());
    }
}
