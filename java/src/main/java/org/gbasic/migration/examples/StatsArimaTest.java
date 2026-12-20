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

public final class StatsArimaTest {
    private StatsArimaTest() {}

    public static void main(String[] args) {
        var y = List.of(
                parse("10.0"), parse("9.4207"), parse("9.1071"), parse("8.6507"), parse("7.9906"), parse("7.5848"), parse("7.813"),
                parse("8.4994"), parse("9.0317"), parse("8.9252"), parse("8.2768"), parse("7.681"), parse("7.685"), parse("8.2849"),
                parse("8.9292"), parse("9.0257"), parse("8.4856"), parse("7.8055"), parse("7.6107"), parse("8.0803"), parse("8.7825"),
                parse("9.0718"), parse("8.6821"), parse("7.9718"), parse("7.5939"), parse("7.8958"), parse("8.6"), parse("9.059"),
                parse("8.8509"), parse("8.1669"), parse("7.636"), parse("7.7462"), parse("8.3962"), parse("8.9885"), parse("8.9784"),
                parse("8.3752"), parse("7.7336"), parse("7.6433"), parse("8.1875"), parse("8.8657"));
        var a1 = Stats.arFit(y, num(1));
        print("ar1 const " + rounded(field(a1, "const"), 6) + " phi " + rounded(item(field(a1, "phi"), 0), 6)
                + " sigma2 " + rounded(field(a1, "sigma2"), 6) + " n " + format(field(a1, "n")));
        print("ar1 aic " + rounded(field(a1, "aic"), 6) + " bic " + rounded(field(a1, "bic"), 6));
        var a2 = Stats.arFit(y, num(2));
        print("ar2 const " + rounded(field(a2, "const"), 6) + " phi " + rounded(item(field(a2, "phi"), 0), 6) + " "
                + rounded(item(field(a2, "phi"), 1), 6));
        print("ar2 aic " + rounded(field(a2, "aic"), 6) + " bic " + rounded(field(a2, "bic"), 6));
        var fc = Stats.arForecast(a2, y, num(4));
        print("ar2 fc " + rounded(item(fc, 0), 6) + " " + rounded(item(fc, 1), 6) + " " + rounded(item(fc, 2), 6)
                + " " + rounded(item(fc, 3), 6));
        var ai = Stats.arimaFit(y, num(1), num(1), num(0));
        print("arima110 const " + rounded(field(ai, "const"), 6) + " phi " + rounded(item(field(ai, "phi"), 0), 6));
        var aifc = Stats.arimaForecast(ai, y, num(3));
        print("arima110 fc " + rounded(item(aifc, 0), 6) + " " + rounded(item(aifc, 1), 6) + " "
                + rounded(item(aifc, 2), 6));
        var cs = Stats.armaCssFit(y, num(1), num(1));
        print("css const " + rounded(field(cs, "const"), 6) + " phi " + rounded(item(field(cs, "phi"), 0), 6)
                + " theta " + rounded(item(field(cs, "theta"), 0), 6) + " sse " + rounded(field(cs, "sse"), 6));
        print("guard_ar " + format(Stats.arFit(List.of(num(1), num(2)), num(3))));
        print("guard_fit " + format(Stats.arimaFit(List.of(num(1), num(2), num(3)), num(5), num(0), num(0))));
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
}
