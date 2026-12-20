package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.number;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsOlsTest {
    private StatsOlsTest() {}

    public static void main(String[] args) {
        var x = List.of(num(1), num(2), num(3), num(4), num(5), num(6), num(7), num(8));
        var y = List.of(number("5.1"), number("7.9"), number("11.2"), number("13.8"),
                number("17.1"), number("19.9"), number("23.2"), number("25.8"));
        var fit = (Map<?, ?>) Stats.ols(y, x);
        print("b0 " + rounded(at(fit, "coefficients", 0), 6));
        print("b1 " + rounded(at(fit, "coefficients", 1), 6));
        print("r2 " + rounded(fit.get("r_squared"), 6));
        print("adj " + rounded(fit.get("adj_r_squared"), 6));
        print("se0 " + rounded(at(fit, "std_errors", 0), 6));
        print("se1 " + rounded(at(fit, "std_errors", 1), 6));
        print("t1 " + rounded(at(fit, "t_values", 1), 4));
        print("p1 " + rounded(at(fit, "p_values", 1), 8));
        print("n " + format(fit.get("n")));
        print("df " + format(fit.get("df")));
        print("resid0 " + rounded(at(fit, "residuals", 0), 6));
        print("fit0 " + rounded(at(fit, "fitted", 0), 6));

        var x1 = List.of(num(1), num(2), num(3), num(4), num(5), num(6));
        var x2 = List.of(num(2), num(1), num(4), num(3), num(6), num(5));
        var y2 = List.of(number("4.0"), number("5.1"), number("9.9"),
                number("11.2"), number("16.8"), number("17.9"));
        var multiple = (Map<?, ?>) Stats.ols(y2, List.of(x1, x2));
        print("m_b0 " + rounded(at(multiple, "coefficients", 0), 6));
        print("m_b1 " + rounded(at(multiple, "coefficients", 1), 6));
        print("m_b2 " + rounded(at(multiple, "coefficients", 2), 6));
        print("m_r2 " + rounded(multiple.get("r_squared"), 6));
        print("m_df " + format(multiple.get("df")));

        print("empty " + format(Stats.ols(List.of(), List.of())));
        print("under " + format(Stats.ols(List.of(num(1), num(2)), List.of(List.of(num(1), num(2))))));
        print("mismatch " + format(Stats.ols(List.of(num(1), num(2), num(3)), List.of(List.of(num(1), num(2))))));
    }

    private static Object at(Map<?, ?> model, String field, int index) {
        return ((List<?>) model.get(field)).get(index);
    }

    private static String rounded(Object value, int places) {
        return format(((GbNumber) value).round(places));
    }
}
