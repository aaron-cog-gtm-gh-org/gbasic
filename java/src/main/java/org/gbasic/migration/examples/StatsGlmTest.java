package org.gbasic.migration.examples;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsGlmTest {
    private StatsGlmTest() {}

    public static void main(String[] args) {
        var x1 = dataset("""
                0.4412 -0.3309 2.4308 -0.2521 0.1096 1.5825 -0.9092 -0.5916 0.1876 -0.3299 -1.1928 -0.2049
                -0.3588 0.6035 -1.6648 -0.7002 1.1514 1.8573 -1.5112 0.6448 -0.9806 -0.8569 -0.8719 -0.4225
                0.9964 0.7124 0.0591 -0.3633 0.0033 -0.1059 0.7931 -0.6316 -0.0062 -0.1011 -0.0523 0.2492
                0.1977 1.3348 -0.0869 1.5615 -0.3059 -0.4777 0.1007 0.3554 0.2696 1.292 1.1393 0.4944 -0.3363
                -0.1006 1.4134 0.2213 -1.3108 -0.6896 -0.5775 1.1522 -0.1072 2.2601 0.6566 0.1248 -0.4357
                0.9722 -0.2407 -0.8241 0.5681 0.0128 1.1891 -0.0736 -2.8597 0.7894 -1.8777 1.5388 1.8214 -0.427
                -1.1647 -1.3971 0.8727 -0.2021 -0.5984 -0.2434
                """);
        var x2 = dataset("""
                1.0534 1.3217 1.786 1.9303 1.5399 1.5182 1.4201 1.4031 1.5347 1.9487 0.7474 0.1661 0.4793 0.443
                0.7272 1.6206 0.1202 0.8995 1.6263 0.5285 0.1268 0.4842 0.1701 1.6156 0.3405 0.3907 1.6293
                1.6206 1.1787 1.8295 0.1196 1.93 1.142 0.605 1.6514 1.3188 1.973 0.215 1.1618 0.9457 1.3045
                0.4837 0.0623 1.0885 0.7294 1.7847 0.9187 0.8373 1.2658 1.0544 1.9224 1.578 0.9934 0.4223 1.208
                1.4972 1.5117 1.987 0.437 0.8513 0.8477 0.6373 0.7307 0.9559 1.0842 0.5305 0.2687 0.6038 0.273
                0.6354 1.3584 1.2027 1.9945 1.1218 1.0975 1.2847 1.4536 1.2316 1.177 1.21
                """);
        var yb = dataset("""
                1 0 1 1 1 1 0 1 1 1 1 1 1 1 0 1 1 1 0 1 0 1 0 0 1 1 1 0 0 0 1 1 0 1 1 1 1 1 1 1 0 0 1 0 1 1 1 1
                1 0 1 1 0 1 1 0 1 1 1 1 0 0 0 1 1 1 1 0 0 1 0 1 1 1 0 0 1 0 0 1
                """);
        var yc = dataset("""
                0 0 2 0 1 0 0 0 0 1 0 2 0 2 0 0 1 1 0 2 0 0 0 1 6 3 4 0 0 1 2 0 1 1 2 0 0 3 0 2 0 0 2 2 0 0 2 2
                0 2 4 0 0 0 0 2 2 4 3 1 0 0 1 0 1 4 4 0 0 0 0 1 0 0 0 1 1 0 0 1
                """);
        var yo = dataset("""
                1 0 2 0 1 1 0 0 0 0 0 2 0 2 0 0 0 1 1 1 0 0 0 0 1 0 0 0 0 0 1 0 2 0 0 2 0 0 0 2 0 0 1 0 2 0 1 1
                0 0 0 1 0 0 0 0 0 0 0 0 1 0 1 0 0 0 0 0 0 1 0 1 0 0 0 0 0 0 0 0
                """);
        var ym = dataset("""
                2 2 1 2 2 0 2 0 2 2 0 1 0 1 2 2 0 1 2 1 2 2 1 2 1 2 2 0 1 0 1 2 2 2 2 0 0 1 1 1 2 0 0 0 2 0 2 0
                2 0 2 0 2 1 2 1 2 2 2 2 2 1 1 1 0 0 1 0 2 1 1 1 0 0 0 2 0 1 2 1
                """);

        var lg = Stats.logisticRegression(yb, List.of(x1, x2));
        print("logit prsq " + rounded(field(lg, "pseudo_r2"), 5));
        var orr = Stats.oddsRatios(lg, parse("0.95"));
        print("logit or1 " + rounded(field(at(orr, 1), "odds_ratio"), 4)
                + " ci " + rounded(field(at(orr, 1), "ci_low"), 4)
                + " " + rounded(field(at(orr, 1), "ci_high"), 4));
        var ci = Stats.confInt(lg, parse("0.95"));
        print("logit ci1 " + rounded(field(at(ci, 1), "low"), 4)
                + " " + rounded(field(at(ci, 1), "high"), 4));
        var me = Stats.marginalEffects(lg, List.of(x1, x2));
        print("logit ame " + rounded(at(field(me, "effects"), 0), 5)
                + " " + rounded(at(field(me, "effects"), 1), 5)
                + " se " + rounded(at(field(me, "std_errors"), 0), 5)
                + " " + rounded(at(field(me, "std_errors"), 1), 5));

        var pb = Stats.probitRegression(yb, List.of(x1, x2));
        print("probit b " + rounded(at(field(pb, "coefficients"), 0), 4)
                + " " + rounded(at(field(pb, "coefficients"), 1), 4)
                + " " + rounded(at(field(pb, "coefficients"), 2), 4));
        print("probit se " + rounded(at(field(pb, "std_errors"), 0), 4)
                + " " + rounded(at(field(pb, "std_errors"), 1), 4)
                + " " + rounded(at(field(pb, "std_errors"), 2), 4));
        print("probit ll " + rounded(field(pb, "log_likelihood"), 4)
                + " aic " + rounded(field(pb, "aic"), 4));
        var pme = Stats.marginalEffects(pb, List.of(x1, x2));
        print("probit ame " + rounded(at(field(pme, "effects"), 0), 5)
                + " " + rounded(at(field(pme, "effects"), 1), 5)
                + " se " + rounded(at(field(pme, "std_errors"), 0), 5)
                + " " + rounded(at(field(pme, "std_errors"), 1), 5));

        var nb = Stats.negbinomRegression(yc, List.of(x1, x2));
        print("negbin b " + rounded(at(field(nb, "coefficients"), 0), 4)
                + " " + rounded(at(field(nb, "coefficients"), 1), 4)
                + " " + rounded(at(field(nb, "coefficients"), 2), 4));
        print("negbin se " + rounded(at(field(nb, "std_errors"), 0), 4)
                + " " + rounded(at(field(nb, "std_errors"), 1), 4)
                + " " + rounded(at(field(nb, "std_errors"), 2), 4));
        print("negbin alpha " + rounded(field(nb, "alpha"), 4)
                + " ll " + rounded(field(nb, "log_likelihood"), 4)
                + " aic " + rounded(field(nb, "aic"), 4));

        var orl = Stats.ordinalRegression(yo, List.of(x1, x2));
        print("ordinal b " + rounded(at(field(orl, "coefficients"), 0), 4)
                + " " + rounded(at(field(orl, "coefficients"), 1), 4));
        print("ordinal se " + rounded(at(field(orl, "std_errors"), 0), 4)
                + " " + rounded(at(field(orl, "std_errors"), 1), 4));
        print("ordinal cuts " + rounded(at(field(orl, "cutpoints"), 0), 4)
                + " " + rounded(at(field(orl, "cutpoints"), 1), 4)
                + " ll " + rounded(field(orl, "log_likelihood"), 4));
        print("ordinal prsq " + rounded(field(orl, "pseudo_r2"), 5));

        var mn = Stats.multinomialRegression(ym, List.of(x1, x2));
        print("mnl cat1 " + rounded(at(at(field(mn, "coefficients"), 0), 0), 4)
                + " " + rounded(at(at(field(mn, "coefficients"), 0), 1), 4)
                + " " + rounded(at(at(field(mn, "coefficients"), 0), 2), 4));
        print("mnl cat2 " + rounded(at(at(field(mn, "coefficients"), 1), 0), 4)
                + " " + rounded(at(at(field(mn, "coefficients"), 1), 1), 4)
                + " " + rounded(at(at(field(mn, "coefficients"), 1), 2), 4));
        print("mnl se1 " + rounded(at(at(field(mn, "std_errors"), 0), 0), 4)
                + " " + rounded(at(at(field(mn, "std_errors"), 0), 1), 4)
                + " " + rounded(at(at(field(mn, "std_errors"), 0), 2), 4));
        print("mnl ll " + rounded(field(mn, "log_likelihood"), 4)
                + " aic " + rounded(field(mn, "aic"), 4));
        print("mnl prsq " + rounded(field(mn, "pseudo_r2"), 5));

        print("guard_ord " + format(Stats.ordinalRegression(List.of(num(0), num(1)), List.of())));
        print("guard_mnl " + format(Stats.multinomialRegression(List.of(num(0), num(1)), List.of(List.of(num(1), num(2))))));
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
