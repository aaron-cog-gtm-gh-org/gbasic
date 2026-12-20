package org.gbasic.migration.examples;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsGlmFactorsTest {
    private StatsGlmFactorsTest() {}

    public static void main(String[] args) {
        var x1 = dataset("""
                0.001 -0.29 -1.116 -0.013 -0.378 -0.481 -1.517 -0.491 -0.241 -0.648 0.636 1.74 0.297 0.708
                1.823 0.431 1.543 -0.901 -0.137 1.298 0.675 0.032 0.918 0.381 0.516 -0.355 0.209 0.328 -0.498
                -2.092 -0.083 2.455 -2.672 -0.913 -0.227 0.269 1.13 1.042 1.304 1.389 -0.656 -0.056 -0.5 0.436
                -0.376 -0.923 1.917 -0.15 -0.639 0.825 -1.211 -0.503 -0.702 -1.974 -2.656 -0.058 -0.656 -0.662
                0.769 -0.899
                """);
        var g = List.of(("A C C B C C A B A B A B C B C C B C B C B A A C A B C A B B "
                + "C C C A B A C A A B C A C A B C A B B B B A C B B A C C B A").split(" "));
        var y = dataset("""
                1.716 0.393 -0.786 3.275 0.252 -0.056 0.083 2.451 1.938 2.229 2.665 6.746 0.822 3.599 3.091
                0.918 5.026 -0.728 2.084 2.926 3.126 1.036 2.826 1.068 3.505 2.158 1.402 3.246 2.781 -0.319
                0.605 4.481 -3.399 0.606 2.88 2.42 1.477 3.937 3.98 5.179 -0.489 1.601 -0.521 2.672 2.131
                -0.358 4.594 3.077 2.267 3.981 1.223 1.526 0.396 -0.785 -1.361 1.892 -0.822 -0.701 4.158 0.703
                """);

        var d = Stats.dummyCode(g);
        print("levels " + at(field(d, "levels"), 0) + " " + at(field(d, "levels"), 1)
                + " " + at(field(d, "levels"), 2) + " ref " + field(d, "reference"));

        var m = Stats.ols(y, List.of(x1, at(field(d, "columns"), 0), at(field(d, "columns"), 1)));
        print("main b " + rounded(at(field(m, "coefficients"), 0), 4)
                + " x1 " + rounded(at(field(m, "coefficients"), 1), 4)
                + " B " + rounded(at(field(m, "coefficients"), 2), 4)
                + " C " + rounded(at(field(m, "coefficients"), 3), 4));
        print("main r2 " + rounded(field(m, "r_squared"), 4));

        var xB = Stats.interaction(x1, at(field(d, "columns"), 0));
        var xC = Stats.interaction(x1, at(field(d, "columns"), 1));
        var mi = Stats.ols(y, List.of(x1, at(field(d, "columns"), 0), at(field(d, "columns"), 1), xB, xC));
        print("intr b " + rounded(at(field(mi, "coefficients"), 0), 4)
                + " x1 " + rounded(at(field(mi, "coefficients"), 1), 4)
                + " B " + rounded(at(field(mi, "coefficients"), 2), 4)
                + " C " + rounded(at(field(mi, "coefficients"), 3), 4));
        print("intr x1B " + rounded(at(field(mi, "coefficients"), 4), 4)
                + " x1C " + rounded(at(field(mi, "coefficients"), 5), 4)
                + " r2 " + rounded(field(mi, "r_squared"), 4));

        print("guard_dummy " + format(Stats.dummyCode(List.of("A", "A"))));
        print("guard_intr " + format(Stats.interaction(List.of(num(1), num(2)), List.of(num(1)))));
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

    private static List<GbNumber> dataset(String literals) {
        return Arrays.stream(literals.strip().split("\\s+")).map(GbNumber::parse).toList();
    }
}
